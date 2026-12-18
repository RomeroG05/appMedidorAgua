# App Medidor de Agua

Aplicación Android (Kotlin + Views/XML) para **registrar medidores de agua en campo**. El operador escribe el código, el número del medidor y el barrio; la app toma automáticamente la **ubicación GPS** del teléfono y guarda todo en una base de datos **SQLite local**. Una segunda pestaña muestra el **historial** de los registros guardados.

- Funciona sin conexión a internet (todo se guarda en el teléfono).
- `minSdk` / `targetSdk`: ver [app/build.gradle.kts](app/build.gradle.kts).
- Paquete: `com.example.appmedidoragua`.

---

## Capturas de pantalla

Capturas tomadas en un teléfono físico (Samsung, 1440×3120) ejecutando la app.

| 1. Formulario vacío | 2. Formulario completo | 3. Registro guardado | 4. Historial |
|:---:|:---:|:---:|:---:|
| <img src="docs/capturas/registro.png" width="200"/> | <img src="docs/capturas/formulario_completo.png" width="200"/> | <img src="docs/capturas/guardado.png" width="200"/> | <img src="docs/capturas/historial.png" width="200"/> |

### 1. Formulario vacío (pestaña **Registrar**)
Es la pantalla que se abre al iniciar la app.
- **Código del medidor**, **Número del medidor** y **Barrio**: campos de texto obligatorios.
- **Ubicación automática**: muestra el estado del GPS (buscando, disponible, sin permiso, desactivada o sin señal), la precisión aproximada en metros y la **latitud/longitud** actuales. No se pueden escribir a mano: siempre vienen del sensor.
- **Actualizar ubicación**: vuelve a pedir la ubicación. Si falta el permiso lo solicita, y si el GPS está apagado abre los ajustes de ubicación.
- **Guardar medidor**: aparece **deshabilitado** (gris) mientras falte algún campo o no haya una ubicación válida.

### 2. Formulario completo
Cuando los tres campos tienen texto **y** hay una ubicación reciente (menos de 60 s), el botón **Guardar medidor** se habilita.

### 3. Registro guardado
Al tocar **Guardar medidor** el registro se inserta en SQLite en un hilo de fondo. Si sale bien:
- aparece el mensaje *"Medidor guardado correctamente."* (Snackbar),
- los campos se limpian y el cursor vuelve a **Código** para registrar el siguiente medidor.

Si la base de datos falla se muestra un mensaje de error y no se pierde lo escrito.

### 4. Historial
La pestaña **Historial** lista todos los medidores guardados, **del más reciente al más antiguo**, mostrando el **código** y la **fecha de registro** (`dd/MM/yyyy`). Se recarga cada vez que se abre la pestaña. Si no hay registros muestra un mensaje de lista vacía.

---

## Arquitectura

```
app/src/main/java/com/example/appmedidoragua/
├── MainActivity.kt                 → Pestañas Historial / Registrar
├── registro/
│   ├── RegistroFragment.kt         → Formulario, permisos y botón Guardar
│   ├── RegistroViewModel.kt        → Guarda/lee en segundo plano y expone LiveData
│   └── UbicacionMedidor.kt         → Obtención de GPS con LocationManager
├── historial/
│   └── HistorialFragment.kt        → Lista de registros (ListView)
└── data/
    ├── MedidorContract.kt          → Nombres de BD, tabla y columnas
    ├── MedidorDatabaseHelper.kt    → SQLiteOpenHelper: crea la tabla
    ├── MedidorRepository.kt        → INSERT y SELECT sobre SQLite
    └── RegistroMedidor.kt          → Modelos + validación
```

Flujo de datos:

```
RegistroFragment ──guardar()──▶ RegistroViewModel ──executor──▶ MedidorRepository ──insertOrThrow──▶ SQLite (medidores.db)
                                        │
HistorialFragment ◀──LiveData historial─┘◀──────── listarRegistros() ◀── query ORDER BY fecha DESC ──┘
```

Ambos fragments comparten **el mismo `RegistroViewModel`** (con alcance de la Activity), así el estado de guardado sobrevive a la rotación y el historial usa el mismo repositorio.

---

## Partes esenciales del código

### `MainActivity` – navegación por pestañas
[MainActivity.kt](app/src/main/java/com/example/appmedidoragua/MainActivity.kt)

Usa un `TabLayout` con dos pestañas. En lugar de recrear fragments, los **oculta/muestra** y limita su ciclo de vida con `setMaxLifecycle`, de modo que solo el visible queda en `RESUMED` (el GPS solo corre cuando el formulario está en pantalla). La pestaña seleccionada se guarda en `onSaveInstanceState`.

```kotlin
manager.beginTransaction().apply {
    manager.fragments.forEach { fragment ->
        if (fragment !== selected) {
            hide(fragment)
            setMaxLifecycle(fragment, Lifecycle.State.STARTED)
        }
    }
    if (!selected.isAdded) add(R.id.tab_content, selected, tag)
    show(selected)
    setMaxLifecycle(selected, Lifecycle.State.RESUMED)
}.commitNow()
```

### `UbicacionMedidor` – GPS
[UbicacionMedidor.kt](app/src/main/java/com/example/appmedidoragua/registro/UbicacionMedidor.kt)

- Pide actualizaciones a los proveedores `GPS`, `NETWORK` y `FUSED` (solo red/fused si el permiso es aproximado).
- Cada segundo revisa si se revocó el permiso, si se apagó la ubicación o si pasaron **30 s sin señal**.
- `ubicacionActual()` solo devuelve una ubicación si es **reciente (≤ 60 s)** y con coordenadas válidas. *Nunca inventa coordenadas.*
- Se inicia en `onResume` y se detiene en `onPause` del formulario para ahorrar batería.

### `RegistroFragment` – formulario y permisos
[RegistroFragment.kt](app/src/main/java/com/example/appmedidoragua/registro/RegistroFragment.kt)

- Solicita `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` con `RequestMultiplePermissions`; si el usuario lo negó antes, explica el motivo o lleva a los ajustes de la app.
- `actualizarGuardar()` habilita el botón solo si los 3 campos están llenos, hay ubicación y no se está guardando.
- `guardar()` arma un `NuevoMedidor` con el texto de los campos + latitud/longitud y lo envía al ViewModel.

### `RegistroViewModel` – trabajo en segundo plano
[RegistroViewModel.kt](app/src/main/java/com/example/appmedidoragua/registro/RegistroViewModel.kt)

SQLite no debe usarse en el hilo principal, así que el ViewModel usa un `Executors.newSingleThreadExecutor()` y publica el resultado con un `Handler` del hilo principal:

```kotlin
fun guardar(nuevo: NuevoMedidor) {
    if (mutableEstado.value == EstadoGuardado.GUARDANDO) return   // evita doble toque
    mutableEstado.value = EstadoGuardado.GUARDANDO
    executor.execute {
        val resultado = try {
            repository.guardar(nuevo)
            EstadoGuardado.GUARDADO
        } catch (_: SQLiteException) { EstadoGuardado.ERROR }
          catch (_: IllegalArgumentException) { EstadoGuardado.ERROR }
        mainHandler.post { mutableEstado.value = resultado }
    }
}
```

Estados: `LISTO → GUARDANDO → GUARDADO | ERROR → LISTO`.

### `HistorialFragment` – lista
[HistorialFragment.kt](app/src/main/java/com/example/appmedidoragua/historial/HistorialFragment.kt)

En `onResume` llama a `model.cargarHistorial()` y observa `historial` (LiveData). Muestra cada registro con un `SimpleAdapter` sobre `simple_list_item_2` (código arriba, fecha abajo). Si la lectura falla (`null`) muestra un mensaje de error; si está vacía, el mensaje de lista vacía.

---

## Uso de SQLite

La persistencia usa la API nativa de Android **`android.database.sqlite`** (`SQLiteOpenHelper` + `SQLiteDatabase`), sin Room ni librerías externas. Todo vive en el paquete [`data/`](app/src/main/java/com/example/appmedidoragua/data).

### Dónde se usa

| Archivo | Rol |
|---|---|
| [MedidorContract.kt](app/src/main/java/com/example/appmedidoragua/data/MedidorContract.kt) | Constantes: nombre de la BD, versión, tabla y columnas. |
| [MedidorDatabaseHelper.kt](app/src/main/java/com/example/appmedidoragua/data/MedidorDatabaseHelper.kt) | Crea la base `medidores.db` y la tabla en `onCreate`. |
| [MedidorRepository.kt](app/src/main/java/com/example/appmedidoragua/data/MedidorRepository.kt) | Único punto que lee/escribe (`guardar`, `listarRegistros`). |
| [RegistroMedidor.kt](app/src/main/java/com/example/appmedidoragua/data/RegistroMedidor.kt) | Modelo leído (`RegistroMedidor`) y modelo a insertar con validación (`NuevoMedidor`). |
| [RegistroViewModel.kt](app/src/main/java/com/example/appmedidoragua/registro/RegistroViewModel.kt) | Llama al repositorio en un hilo de fondo. |

### 1. Contrato (esquema)

```kotlin
object MedidorContract {
    const val DATABASE_NAME = "medidores.db"
    const val DATABASE_VERSION = 1
    const val TABLE = "registros_medidores"
    const val ID = "_id"
    const val CODIGO = "codigo"
    const val NUMERO = "numero_medidor"
    const val BARRIO = "barrio"
    const val LATITUD = "latitud"
    const val LONGITUD = "longitud"
    const val FECHA = "fecha_registro"
}
```

### 2. Creación de la tabla – `MedidorDatabaseHelper`

`SQLiteOpenHelper` crea el archivo `/data/data/com.example.appmedidoragua/databases/medidores.db` la primera vez que se abre y ejecuta `onCreate`:

```sql
CREATE TABLE registros_medidores (
    _id             INTEGER PRIMARY KEY AUTOINCREMENT,
    codigo          TEXT    NOT NULL CHECK(length(trim(codigo)) > 0),
    numero_medidor  TEXT    NOT NULL CHECK(length(trim(numero_medidor)) > 0),
    barrio          TEXT    NOT NULL CHECK(length(trim(barrio)) > 0),
    latitud         REAL    NOT NULL CHECK(latitud BETWEEN -90 AND 90),
    longitud        REAL    NOT NULL CHECK(longitud BETWEEN -180 AND 180),
    fecha_registro  INTEGER NOT NULL
);
CREATE INDEX idx_registros_fecha ON registros_medidores (fecha_registro DESC, _id DESC);
```

Decisiones importantes:
- **`codigo` y `numero_medidor` son `TEXT`**, no números, para conservar ceros a la izquierda (`0012345`).
- Restricciones **`CHECK`** a nivel de base de datos: aunque falle la validación en Kotlin, SQLite rechaza textos vacíos o coordenadas fuera de rango.
- **`fecha_registro`** se guarda como `INTEGER` (milisegundos Unix UTC) y se formatea solo al mostrarla.
- El **índice** acelera el `ORDER BY` del historial.
- `onUpgrade` lanza un error intencional: al subir `DATABASE_VERSION` hay que escribir una migración que **no borre registros**.

### 3. Insertar – `MedidorRepository.guardar()`

```kotlin
@WorkerThread
fun guardar(nuevo: NuevoMedidor): RegistroMedidor {
    val dato = nuevo.validado()                    // trim + require(...)
    val fecha = System.currentTimeMillis()
    val values = ContentValues().apply {
        put(MedidorContract.CODIGO, dato.codigo)
        put(MedidorContract.NUMERO, dato.numeroMedidor)
        put(MedidorContract.BARRIO, dato.barrio)
        put(MedidorContract.LATITUD, dato.latitud)
        put(MedidorContract.LONGITUD, dato.longitud)
        put(MedidorContract.FECHA, fecha)
    }
    val id = helper.writableDatabase.insertOrThrow(MedidorContract.TABLE, null, values)
    return RegistroMedidor(id, dato.codigo, dato.numeroMedidor, dato.barrio, dato.latitud, dato.longitud, fecha)
}
```

- `ContentValues` + `insertOrThrow` evita armar SQL a mano (sin riesgo de inyección SQL).
- `insertOrThrow` lanza `SQLException` si se viola un `CHECK`, y el ViewModel lo convierte en estado `ERROR`.

### 4. Consultar – `MedidorRepository.listarRegistros()`

```kotlin
@WorkerThread
fun listarRegistros(): List<RegistroMedidor> {
    val c = MedidorContract
    return helper.readableDatabase.query(
        c.TABLE, arrayOf(c.ID, c.CODIGO, c.NUMERO, c.BARRIO, c.LATITUD, c.LONGITUD, c.FECHA),
        null, null, null, null, "${c.FECHA} DESC, ${c.ID} DESC"
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(RegistroMedidor(
                    cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                    cursor.getString(3), cursor.getDouble(4), cursor.getDouble(5), cursor.getLong(6)
                ))
            }
        }
    }
}
```

Equivale a `SELECT ... FROM registros_medidores ORDER BY fecha_registro DESC, _id DESC`. El `use { }` cierra el `Cursor` automáticamente; el `_id` desempata registros guardados en el mismo milisegundo.

### 5. Una sola instancia

`MedidorRepository.getInstance(context)` es un *singleton* con doble verificación (`@Volatile` + `synchronized`), de modo que toda la app comparte **un único `SQLiteOpenHelper`** (y una única conexión), como recomienda Android.

### Ver la base de datos en el dispositivo

En Android Studio: **View → Tool Windows → App Inspection → Database Inspector**, selecciona el proceso `com.example.appmedidoragua` y abre `medidores.db` → `registros_medidores`.

---

## Pruebas

| Prueba | Tipo | Qué verifica |
|---|---|---|
| [NuevoMedidorTest.kt](app/src/test/java/com/example/appmedidoragua/data/NuevoMedidorTest.kt) | Unitaria (JVM) | Validación y limpieza de `NuevoMedidor`. |
| [MedidorRepositoryTest.kt](app/src/androidTest/java/com/example/appmedidoragua/data/MedidorRepositoryTest.kt) | Instrumentada (SQLite real) | Que se persisten todos los campos al reabrir la BD, que el historial sale en orden descendente (con desempate por id), que un código repetido no sobrescribe y que un dato inválido no deja registros parciales. Usa una BD separada (`medidores-instrumentation.db`). |

```bash
./gradlew test                    # pruebas unitarias
./gradlew connectedAndroidTest    # pruebas instrumentadas (requiere dispositivo/emulador)
```

---

## Cómo ejecutar

1. Abrir el proyecto en Android Studio.
2. Conectar un teléfono o iniciar un emulador (en el emulador, enviar una ubicación desde **Extended Controls → Location**).
3. Ejecutar la configuración **app** (▶).
4. Aceptar el permiso de ubicación cuando se solicite.

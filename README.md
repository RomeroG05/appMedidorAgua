# App Medidor de Agua

App Android hecha en **Kotlin** con vistas **XML** para registrar en campo las lecturas de los medidores de agua. En cada lectura se guardan estos datos:

- el **código del medidor**,
- el **número medido o consumido**,
- el **barrio**,
- la **latitud y longitud** donde está el medidor, tomadas con el GPS del celular,
- la **fecha** de la lectura, que se pone sola.

Todo se guarda en una base de datos **SQLite** dentro del mismo celular, así que la app **no necesita internet**.

| Dato | Valor |
|---|---|
| Lenguaje | Kotlin |
| Interfaz | XML (`ConstraintLayout` + Material 3) |
| Base de datos | SQLite (`SQLiteOpenHelper`) |
| Ubicación | Google Play Services – `FusedLocationProviderClient` |
| Paquete | `com.example.appmedidoragua` |
| SDK | `minSdk 37` / `targetSdk 37` |

---

## Índice

1. [Pantallas](#pantallas)
2. [Estructura del proyecto](#estructura-del-proyecto)
3. [Flujo completo de la app](#flujo-completo-de-la-app)
4. [SQLite: cómo funciona y dónde está](#sqlite-cómo-funciona-y-dónde-está)
5. [Ubicación GPS](#ubicación-gps)
6. [Pantalla de registro (MainActivity)](#pantalla-de-registro-mainactivity)
7. [Pantalla de historial (Historial)](#pantalla-de-historial-historial)
8. [Cómo ejecutarlo](#cómo-ejecutarlo)
9. [Cómo ver los datos guardados](#cómo-ver-los-datos-guardados)

---

## Pantallas

| Registro | Historial |
|:---:|:---:|
| <img src="docs/capturas/principal.png" width="260"> | <img src="docs/capturas/historial.png" width="260"> |

### Registro (`MainActivity`)

Es la pantalla que se abre al iniciar la app.

| Elemento | Qué hace |
|---|---|
| **Código del medidor** | Identificador del medidor. Se guarda como texto para no perder los ceros a la izquierda (`007`). |
| **Número medido o consumido** | Lectura del medidor. El teclado es numérico con decimales (`numberDecimal`). |
| **Barrio** | Sector donde está el medidor. Pone en mayúscula la primera letra de cada palabra (`textCapWords`). |
| **Latitud / Longitud** | Son de **solo lectura** (`focusable="false"`). No se escriben a mano: se llenan con el botón de abajo. |
| **Calcular latitud y longitud** | Pide la ubicación actual al GPS y la muestra en los dos campos. |
| **Guardar** | Revisa los datos y guarda la medición en SQLite. Después limpia el formulario. |
| **Ver historial** | Abre la pantalla de historial. |

### Historial (`Historial`)

| Elemento | Qué hace |
|---|---|
| **Lista** | Muestra cada medición como `número. código / fecha`. La **más reciente aparece primero**. |
| **"Aún no hay mediciones guardadas"** | Mensaje que solo aparece cuando la tabla está vacía. |
| **Regresar** | Cierra el historial y vuelve al registro (`finish()`). |

---

## Estructura del proyecto

```
app/src/main/
├── AndroidManifest.xml          → permisos de ubicación y las 2 activities
├── java/com/example/appmedidoragua/
│   ├── MainActivity.kt          → pantalla de registro: GPS, validación y guardado
│   ├── Historial.kt             → pantalla de historial: lee SQLite y llena el ListView
│   └── BaseDatos.kt             → TODO lo de SQLite: crear tabla, insertar y consultar
└── res/layout/
    ├── activity_main.xml        → diseño del formulario
    └── historial.xml            → diseño de la lista
```

| Archivo | Partes más importantes |
|---|---|
| [BaseDatos.kt](app/src/main/java/com/example/appmedidoragua/BaseDatos.kt) | `onCreate` (crea la tabla), `guardarMedicion` (INSERT), `obtenerHistorial` (SELECT) |
| [MainActivity.kt](app/src/main/java/com/example/appmedidoragua/MainActivity.kt) | `CalcularUbicacion`, `Guardar`, `IrHistorial` |
| [Historial.kt](app/src/main/java/com/example/appmedidoragua/Historial.kt) | `onCreate` (carga la lista), `RegresarMain` |
| [AndroidManifest.xml](app/src/main/AndroidManifest.xml) | Permisos `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION`, y la declaración de `Historial` |
| [app/build.gradle.kts](app/build.gradle.kts) | Dependencia `play-services-location` |

Los botones se conectan con el código mediante el atributo `android:onClick` del XML. Por ejemplo, `android:onClick="Guardar"` en `activity_main.xml` llama a `fun Guardar(view: View)` en `MainActivity`.

---

## Flujo completo de la app

```
┌──────────────────────── MainActivity ────────────────────────┐
│                                                              │
│  1. Usuario escribe código, consumo y barrio                 │
│  2. Toca "Calcular latitud y longitud"                       │
│        └─▶ CalcularUbicacion()                               │
│              ├─ ¿hay permiso? NO → lo pide y termina         │
│              └─ SÍ → FusedLocationProviderClient             │
│                        └─▶ guarda latitud/longitud en        │
│                            variables y las muestra           │
│  3. Toca "Guardar"                                           │
│        └─▶ Guardar()                                         │
│              ├─ ¿campos vacíos?     → Toast y termina        │
│              ├─ ¿sin ubicación?     → Toast y termina        │
│              └─ BaseDatos(this).guardarMedicion(...)         │
│                        └─▶ INSERT INTO mediciones  ─────┐    │
│                 limpia el formulario                    │    │
│  4. Toca "Ver historial" → startActivity(Historial)     │    │
└─────────────────────────────────────────────────────────┼────┘
                                                          ▼
                                            ┌──── medidor.db ────┐
                                            │  tabla mediciones  │
                                            └─────────┬──────────┘
┌──────────────────────── Historial ────────────────────┼──────┐
│  BaseDatos(this).obtenerHistorial()                   │      │
│        └─▶ SELECT codigo, fecha ... ORDER BY id DESC ◀┘      │
│  ArrayAdapter → ListView                                     │
│  "Regresar" → finish()                                       │
└──────────────────────────────────────────────────────────────┘
```

---

## SQLite: cómo funciona y dónde está

Toda la parte de base de datos está en **un solo archivo**: [BaseDatos.kt](app/src/main/java/com/example/appmedidoragua/BaseDatos.kt). Usa la API de SQLite que trae Android (`android.database.sqlite`), sin Room ni otras librerías.

### ¿Dónde se guarda la base de datos?

Dentro del celular, en la carpeta privada de la app:

```
/data/data/com.example.appmedidoragua/databases/medidor.db
```

- Solo esta app puede leer ese archivo; otras apps no tienen acceso.
- Los datos **se mantienen** aunque se cierre la app o se reinicie el celular.
- Se **borran** si se desinstala la app o si se usa *Ajustes → Apps → Borrar datos*.

### ¿Dónde se usa en el código?

| Lugar | Qué hace con SQLite |
|---|---|
| `BaseDatos.kt` → `onCreate` | Crea la tabla `mediciones` |
| `BaseDatos.kt` → `guardarMedicion` | Inserta una fila |
| `BaseDatos.kt` → `obtenerHistorial` | Lee las filas para el historial |
| `MainActivity.kt` → `Guardar` | Llama a `BaseDatos(this).guardarMedicion(...)` |
| `Historial.kt` → `onCreate` | Llama a `BaseDatos(this).obtenerHistorial()` |

### 1. La clase `BaseDatos` (SQLiteOpenHelper)

```kotlin
class BaseDatos(context: Context) : SQLiteOpenHelper(context, "medidor.db", null, 1)
```

`SQLiteOpenHelper` es la clase de Android que **abre o crea** la base de datos. Recibe estos parámetros:

| Parámetro | Valor | Significado |
|---|---|---|
| `context` | la Activity | Lo necesita para saber en qué carpeta va la base de datos |
| `name` | `"medidor.db"` | Nombre del archivo de la base de datos |
| `factory` | `null` | Se usa el cursor por defecto |
| `version` | `1` | Versión del esquema. Si se cambia la tabla, hay que subir este número |

**¿Cuándo se crea la base de datos?** No se crea al instanciar `BaseDatos(...)`, sino la **primera vez** que se usa `writableDatabase` o `readableDatabase`:

- Si el archivo `medidor.db` **no existe**, Android lo crea y llama a `onCreate`.
- Si ya existe con la **misma versión**, simplemente lo abre.
- Si existe con una **versión menor**, llama a `onUpgrade`.

### 2. Crear la tabla – `onCreate`

```kotlin
override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
        "CREATE TABLE mediciones (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "codigo TEXT, " +
                "consumo TEXT, " +
                "barrio TEXT, " +
                "latitud REAL, " +
                "longitud REAL, " +
                "fecha TEXT)"
    )
}
```

Estructura de la tabla **`mediciones`**:

| Columna | Tipo SQLite | De dónde viene | Ejemplo |
|---|---|---|---|
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | SQLite lo genera solo (1, 2, 3…) | `3` |
| `codigo` | `TEXT` | Campo *Código del medidor* | `007` |
| `consumo` | `TEXT` | Campo *Número medido o consumido* | `245` |
| `barrio` | `TEXT` | Campo *Barrio* | `San Sebastian` |
| `latitud` | `REAL` (decimal) | GPS | `-3.9874868` |
| `longitud` | `REAL` (decimal) | GPS | `-79.1988403` |
| `fecha` | `TEXT` | Se genera al guardar | `18-12-2026` |

`codigo` es `TEXT` y no `INTEGER` porque así `007` se guarda como `007`; si fuera número, quedaría `7`.

### 3. Actualizar versión – `onUpgrade`

```kotlin
override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    db.execSQL("DROP TABLE IF EXISTS mediciones")
    onCreate(db)
}
```

Solo se ejecuta si se sube el número de versión (de `1` a `2`, por ejemplo). En ese caso **borra la tabla y la vuelve a crear**, así que **se pierden las mediciones guardadas**. Si en el futuro se cambia la tabla y se quieren conservar los datos, aquí habría que usar `ALTER TABLE` en lugar de `DROP TABLE`.

### 4. Guardar una medición – `guardarMedicion` (INSERT)

```kotlin
fun guardarMedicion(codigo: String, consumo: String, barrio: String, latitud: Double, longitud: Double) {
    val fecha = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())

    val valores = ContentValues()
    valores.put("codigo", codigo)
    valores.put("consumo", consumo)
    valores.put("barrio", barrio)
    valores.put("latitud", latitud)
    valores.put("longitud", longitud)
    valores.put("fecha", fecha)

    writableDatabase.insert("mediciones", null, valores)
}
```

Paso a paso:

1. **Fecha automática:** `Date()` toma la fecha actual del celular y `SimpleDateFormat("dd-MM-yyyy")` la convierte en texto, por ejemplo `18-12-2026`.
2. **`ContentValues`:** es un mapa *columna → valor*. Cada `put("columna", valor)` dice qué valor va en qué columna. El `id` no se pone porque lo genera SQLite.
3. **`writableDatabase`:** abre la base de datos en modo escritura. Si es la primera vez, aquí se ejecuta `onCreate`.
4. **`insert("mediciones", null, valores)`:** inserta la fila. Equivale a este SQL:

```sql
INSERT INTO mediciones (codigo, consumo, barrio, latitud, longitud, fecha)
VALUES ('007', '245', 'San Sebastian', -3.9874868, -79.1988403, '18-12-2026');
```

Al usar `ContentValues` en lugar de armar el SQL con `+`, Android escapa los valores solo. Así, un barrio como `O'Higgins` no rompe la consulta y se evita la inyección SQL.

### 5. Leer el historial – `obtenerHistorial` (SELECT)

```kotlin
fun obtenerHistorial(): List<String> {
    val lista = mutableListOf<String>()
    val cursor = readableDatabase.rawQuery(
        "SELECT codigo, fecha FROM mediciones ORDER BY id DESC", null
    )
    var numero = 1
    while (cursor.moveToNext()) {
        val codigo = cursor.getString(0)
        val fecha = cursor.getString(1)
        lista.add("$numero. $codigo / $fecha")
        numero++
    }
    cursor.close()
    return lista
}
```

Paso a paso:

1. **`readableDatabase`:** abre la base de datos en modo lectura.
2. **`rawQuery(...)`:** ejecuta la consulta SQL y devuelve un **`Cursor`**, que funciona como un puntero que recorre los resultados fila por fila.
   - `SELECT codigo, fecha` trae solo esas dos columnas, que son las que muestra el historial.
   - `ORDER BY id DESC` ordena del `id` más alto al más bajo. Como el `id` crece con cada inserción, **el último guardado sale primero**.
3. **`cursor.moveToNext()`:** avanza a la siguiente fila y devuelve `false` cuando ya no hay más. Por eso se usa en el `while`.
4. **`cursor.getString(0)` / `getString(1)`:** leen la columna 0 (`codigo`) y la 1 (`fecha`), en el mismo orden del `SELECT`.
5. **`numero`:** es un contador **solo visual** (1, 2, 3…) y no es el `id` de la tabla. Por eso la lista siempre empieza en 1.
6. **`cursor.close()`:** libera el cursor. Si no se cierra, se desperdicia memoria.

Ejemplo de resultado:

```
1. 025 / 18-12-2026
2. 012 / 18-12-2026
3. 007 / 18-12-2026
```

---

## Ubicación GPS

Está en [MainActivity.kt](app/src/main/java/com/example/appmedidoragua/MainActivity.kt), en la función `CalcularUbicacion`.

### Dependencia

En [app/build.gradle.kts](app/build.gradle.kts):

```kotlin
implementation(libs.play.services.location)
```

Esta dependencia trae `FusedLocationProviderClient`, que combina GPS, Wi-Fi y red móvil para dar la ubicación más precisa disponible.

### Permisos

En [AndroidManifest.xml](app/src/main/AndroidManifest.xml):

```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
```

- `FINE`: ubicación precisa, por GPS.
- `COARSE`: ubicación aproximada, por red.

Como la ubicación es un permiso "peligroso", no basta con el manifest: **también hay que pedirlo mientras la app se ejecuta**.

### Código

```kotlin
fun CalcularUbicacion(view: View) {
    // 1. Si no hay permiso, se pide y se sale
    if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
        && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
    ) {
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101)
        Toast.makeText(this, "Acepte el permiso y presione de nuevo", Toast.LENGTH_SHORT).show()
        return
    }

    // 2. Se pide la ubicación actual con alta precisión
    fusedLocationProviderClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
        .addOnSuccessListener {
            if (it != null) {
                latitud = it.latitude        // se guarda para usarlo en Guardar()
                longitud = it.longitude
                txtLatitud.text = it.latitude.toString()
                txtLongitud.text = it.longitude.toString()
            } else {
                Toast.makeText(this, "Ubicación no disponible, active el GPS", Toast.LENGTH_SHORT).show()
            }
        }
}
```

- `fusedLocationProviderClient` se crea una sola vez en `onCreate` con `LocationServices.getFusedLocationProviderClient(this)`.
- `getCurrentLocation` es **asíncrono**: mientras espera, los campos muestran `calculando...`, y el resultado llega después en `addOnSuccessListener`.
- `latitud` y `longitud` son variables de la Activity (`Double?`). Empiezan en `null` y solo dejan de serlo cuando el GPS responde. `Guardar()` usa ese `null` para saber si ya se calculó la ubicación.
- Si el GPS está apagado, `it` llega en `null` y se avisa al usuario.

---

## Pantalla de registro (MainActivity)

### Guardar

```kotlin
fun Guardar(view: View) {
    val codigo = etCodigo.text.toString().trim()
    val consumo = etConsumo.text.toString().trim()
    val barrio = etBarrio.text.toString().trim()

    // Validación 1: campos llenos
    if (codigo.isEmpty() || consumo.isEmpty() || barrio.isEmpty()) {
        Toast.makeText(this, "Llene todos los campos", Toast.LENGTH_SHORT).show()
        return
    }
    // Validación 2: ubicación calculada
    if (latitud == null || longitud == null) {
        Toast.makeText(this, "Primero calcule la latitud y longitud", Toast.LENGTH_SHORT).show()
        return
    }

    // Guardar en SQLite
    BaseDatos(this).guardarMedicion(codigo, consumo, barrio, latitud!!, longitud!!)
    Toast.makeText(this, "Medición guardada", Toast.LENGTH_SHORT).show()

    // Limpiar para la siguiente medición
    etCodigo.text.clear()
    etConsumo.text.clear()
    etBarrio.text.clear()
    latitud = null
    longitud = null
}
```

- **`trim()`** quita los espacios al inicio y al final, así un campo con solo espacios cuenta como vacío.
- **Las dos validaciones** impiden guardar mediciones incompletas o sin ubicación.
- **`latitud!!`**: el `!!` es seguro aquí porque la validación anterior ya comprobó que no es `null`.
- **Al terminar**, se limpian los campos **y también la ubicación**. Así la siguiente medición obliga a calcular de nuevo la posición del nuevo medidor y no reutiliza la anterior.

### Ir al historial

```kotlin
fun IrHistorial(view: View) {
    startActivity(Intent(this, Historial::class.java))
}
```

---

## Pantalla de historial (Historial)

[Historial.kt](app/src/main/java/com/example/appmedidoragua/Historial.kt)

```kotlin
val lista = BaseDatos(this).obtenerHistorial()   // lee SQLite

val lvHistorial = findViewById<ListView>(R.id.lvHistorial)
lvHistorial.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, lista)

if (lista.isEmpty()) {
    findViewById<TextView>(R.id.txtVacio).visibility = View.VISIBLE
}
```

- **`ArrayAdapter`** convierte la `List<String>` en filas del `ListView`. `simple_list_item_1` es un diseño de Android con un solo texto por fila.
- **`txtVacio`** está oculto (`visibility="gone"`) en el XML y solo se muestra si no hay registros.
- La lista se carga en `onCreate`, o sea, **cada vez que se abre el historial**. Por eso siempre muestra los datos más recientes.
- **Regresar** llama a `finish()`, que cierra esta pantalla y vuelve a `MainActivity` sin crear una nueva.

---

## Cómo ejecutarlo

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/RomeroG05/appMedidorAgua.git
   ```
2. Abrir la carpeta en **Android Studio** y esperar a que termine el **Gradle Sync**.
3. Conectar un celular con *Depuración USB* activada o abrir un emulador. En el emulador, la ubicación se cambia en *Extended controls (⋯) → Location*.
4. Presionar **Run ▶**.
5. La primera vez que se presiona **Calcular latitud y longitud**, Android pide el permiso de ubicación. Hay que aceptarlo y **volver a presionar el botón**.

---

## Cómo ver los datos guardados

### Opción 1: Database Inspector (Android Studio)

1. Con la app abierta en el celular o emulador, ir a **View → Tool Windows → App Inspection**.
2. Seleccionar el proceso `com.example.appmedidoragua`.
3. En la pestaña **Database Inspector**, abrir `medidor.db` → `mediciones`.
4. Ahí se ven todas las columnas, incluidas `consumo`, `barrio`, `latitud` y `longitud`, que no aparecen en el historial de la app. También se pueden ejecutar consultas SQL, por ejemplo:

```sql
SELECT * FROM mediciones WHERE barrio = 'San Sebastian';
SELECT COUNT(*) FROM mediciones;
```

### Opción 2: Device Explorer

**View → Tool Windows → Device Explorer** → `/data/data/com.example.appmedidoragua/databases/medidor.db` → clic derecho → **Save As**. El archivo se puede abrir en la computadora con [DB Browser for SQLite](https://sqlitebrowser.org/).

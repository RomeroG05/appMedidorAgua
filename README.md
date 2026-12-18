# App Medidor de Agua

App Android para registrar las lecturas de los medidores de agua. En cada lectura se anota el código del medidor, el número medido, el barrio y la ubicación GPS. Todo se guarda en una base SQLite dentro del mismo celular, así que no necesita internet.

## Pantallas

| Registro | Historial |
|:---:|:---:|
| <img src="docs/capturas/principal.png" width="260"> | <img src="docs/capturas/historial.png" width="260"> |

**Registro (MainActivity):** se llenan los tres campos, se presiona *Calcular latitud y longitud* y luego *Guardar*. Al guardar, el formulario se limpia para la siguiente lectura.

**Historial:** muestra las mediciones guardadas con el formato `número. código / fecha`. La más reciente sale primero.

## Archivos principales

```
app/src/main/java/com/example/appmedidoragua/
├── MainActivity.kt   pantalla de registro
├── Historial.kt      lista de mediciones
└── BaseDatos.kt      SQLite (crear tabla, guardar, listar)

app/src/main/res/layout/
├── activity_main.xml
└── historial.xml
```

## Cómo funciona

### Base de datos

`BaseDatos` hereda de `SQLiteOpenHelper` y crea la tabla `mediciones` la primera vez que se abre la app:

```kotlin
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
```

La fecha no se escribe a mano: se pone sola al momento de guardar.

```kotlin
val fecha = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
```

### Latitud y longitud

Se usa `FusedLocationProviderClient` de Google Play Services. Si la app todavía no tiene el permiso, primero lo pide.

```kotlin
fusedLocationProviderClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
    .addOnSuccessListener {
        if (it != null) {
            latitud = it.latitude
            longitud = it.longitude
            txtLatitud.text = it.latitude.toString()
            txtLongitud.text = it.longitude.toString()
        }
    }
```

Los permisos están en el `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
```

### Guardar

Antes de guardar se revisa que los campos no estén vacíos y que ya se haya calculado la ubicación:

```kotlin
if (codigo.isEmpty() || consumo.isEmpty() || barrio.isEmpty()) {
    Toast.makeText(this, "Llene todos los campos", Toast.LENGTH_SHORT).show()
    return
}
if (latitud == null || longitud == null) {
    Toast.makeText(this, "Primero calcule la latitud y longitud", Toast.LENGTH_SHORT).show()
    return
}

BaseDatos(this).guardarMedicion(codigo, consumo, barrio, latitud!!, longitud!!)
```

### Historial

La consulta ordena por `id` de mayor a menor, así el último registro guardado queda arriba:

```kotlin
val cursor = readableDatabase.rawQuery(
    "SELECT codigo, fecha FROM mediciones ORDER BY id DESC", null
)
var numero = 1
while (cursor.moveToNext()) {
    lista.add("$numero. ${cursor.getString(0)} / ${cursor.getString(1)}")
    numero++
}
```

Esa lista se muestra en un `ListView` con un `ArrayAdapter`:

```kotlin
lvHistorial.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, lista)
```

## Cómo ejecutarlo

1. Abrir el proyecto en Android Studio y esperar a que termine el Gradle Sync.
2. Conectar un celular o abrir un emulador. En el emulador, la ubicación se puede cambiar en *Extended controls → Location*.
3. Darle a **Run**.
4. La primera vez que se presiona *Calcular latitud y longitud* hay que aceptar el permiso de ubicación y volver a presionar el botón.

Para revisar los datos guardados: **View → Tool Windows → App Inspection → Database Inspector**, base `medidor.db`, tabla `mediciones`.

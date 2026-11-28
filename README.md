# Mesario

App Android en español para llevar el control de ingresos y gastos en pesos colombianos (COP).

- **Resumen** muestra el balance, los ingresos, los gastos y los movimientos del mes. Puedes navegar entre meses, y editar o eliminar un movimiento al tocarlo.
- **Categorías** permite crear grupos de ingresos o gastos y elegir un icono para cada uno.
- **Recurrentes** permite programar movimientos semanales, mensuales o anuales. Al abrir la app se registran las ocurrencias vencidas. Si un mes tiene menos días que el mes de inicio, se usa su último día. Al detener una recurrencia se conserva su historial.

Los datos se guardan localmente. Desinstalar la app elimina los datos del dispositivo.

## Compilación

Abre el proyecto en Android Studio o usa JDK 17 o posterior con Android SDK 35 y Build Tools 34.0.0. Desde la raíz del proyecto, ejecuta:

```sh
./gradlew assembleDebug lintDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`. Para instalarlo en un emulador o dispositivo conectado, ejecuta `./gradlew installDebug`. La app requiere Android 8.0 o posterior.

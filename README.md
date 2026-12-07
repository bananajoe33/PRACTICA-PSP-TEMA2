# Aparcamiento

Simulación de un aparcamiento con 5 plazas y dos puertas, Norte y Sur. Llegan 20 coches, uno cada 200 ms, y cada uno espera una plaza libre, aparca entre 0,5 y 2 segundos y se va. Cada segundo se escribe un informe con los coches que hay dentro, los que esperan y los que se han ido, y al final se escribe un resumen.

## Grupo

| Nombre | Qué ha hecho |
|---|---|
| Farah Mouaouia | `ParkingSimulation`: `main` (grupo de hilos, coches y `ScheduledExecutorService` anidado, llamada a `printSummary`) y `visit` con `finally`. Fases 1, 2 (`visit`) y 4. Depuración con IntelliJ (captura de *Threads* y volcado de hilos explicado). Pruebas con CARS = 100, SPACES = 1 y THREADS = 5. Montar el zip. |
| Adrián de Francisco | `ParkingLot`, plazas: constructor con el `Semaphore`, `enter` (espera de plaza, medición de la espera y mensajes con `log`) y `leave`. Fases 1 y 2. Javadoc de `ParkingLot`, apartados «Cómo se ejecuta» y justificación de cada clase de `java.util.concurrent`. Prueba sin semáforo. |
| Carlos Hurtado | `ParkingLot`, estadísticas: variables atómicas, `ConcurrentHashMap` con `merge`, los cinco getters y los métodos auxiliares. `printSummary` y `report`. Fase 3 entera. Tabla de hilos y recursos compartidos, tabla de pruebas y revisión de la ortografía. |

## Cómo se ejecuta

El proyecto tiene dos clases, `ParkingLot` y `ParkingSimulation`, sin paquete. Se ha probado con Java 25 (Temurin). Hace falta Java 21 o superior, porque se usa `try-with-resources` con `ExecutorService`.

Desde la terminal, en la carpeta del proyecto:

```
javac ParkingLot.java ParkingSimulation.java
java ParkingSimulation
```

Desde IntelliJ IDEA: se abre la carpeta del proyecto con *File → Open*, se abre `ParkingSimulation.java` y se pulsa el botón verde de ejecutar junto a `main`. La clase que se lanza es siempre `ParkingSimulation`.

Para probar otros casos se pueden cambiar las constantes del principio de `ParkingSimulation`:

| Constante | Valor | Qué es |
|---|---|---|
| `SPACES` | 5 | Plazas del aparcamiento |
| `CARS` | 20 | Coches que llegan |
| `THREADS` | 10 | Hilos del grupo de los coches |
| `ARRIVAL_MS` | 200 | Milisegundos entre la llegada de un coche y la del siguiente |
| `MIN_STAY_MS` y `MAX_STAY_MS` | 500 y 2000 | Tiempo que aparca cada coche, al azar entre los dos |
| `GATES` | Norte y Sur | Las puertas: los coches pares entran por la Norte y los impares, por la Sur |

Los tiempos de aparcamiento salen de un `Random` con semilla fija (42), así que son los mismos en todas las ejecuciones. El resumen sale siempre igual, salvo la espera media, que cambia un poco.

## Hilos y recursos compartidos

| Hilo | Qué hace | Qué comparte | Cómo se sincroniza |
|---|---|---|---|
| `main` | Crea el `ParkingLot`, lanza el informe y el grupo de coches, entrega una tarea `visit` por coche y espera `ARRIVAL_MS` entre cada una. Al terminar, escribe el resumen. | El objeto `ParkingLot` y el `Random`. | El `Random` solo lo usa `main`, así que no se comparte. Cuando se cierran los `try-with-resources`, todos los coches se han ido y `main` escribe el resumen sin que nadie más toque los datos. |
| Grupo de hilos de los coches (`pool-2-thread-N`, hasta `THREADS`) | Cada tarea es un coche: entra, aparca durmiendo `stayMs` y sale. | Las plazas (el `Semaphore`) y las estadísticas de `ParkingLot`. | `Semaphore` con un permiso por plaza, con el `release()` en un `finally`. Las estadísticas, con `AtomicInteger`, `AtomicLong` y `ConcurrentHashMap`. |
| Hilo del informe (`pool-1-thread-1`) | Cada segundo llama a `report(lot)` y escribe los coches dentro, esperando y que se han ido. | Las estadísticas de `ParkingLot`, que solo lee. | Las lee con los getters, que usan las variables atómicas. |

`ParkingLot` es segura para hilos. Las plazas están protegidas por un `Semaphore` con tantos permisos como plazas, así que nunca hay más coches dentro que plazas. Cada contador (dentro, esperando, ido y suma de esperas) es una variable atómica y cada operación sobre ellos es una sola llamada atómica. Los coches por puerta se guardan en un `ConcurrentHashMap` y se actualizan con `merge`, que es atómico. Los campos son `final` y el resto de la clase no guarda más estado. Una variable atómica protege una operación y no dos seguidas, por eso cada estadística se actualiza de forma independiente y los informes pueden mostrar un instante intermedio, por ejemplo un coche que ya ha salido y otro que aún no ha entrado.

Clases de `java.util.concurrent` que se usan y por qué:

| Clase | Por qué |
|---|---|
| `Semaphore` | Las plazas son un recurso con varias unidades. Un cerrojo solo dejaría pasar un coche a la vez. El semáforo deja pasar hasta `SPACES` y hace esperar al resto. |
| `ExecutorService` (`newFixedThreadPool`) | Limita el número de hilos a `THREADS` y evita crear un hilo por coche. Con `try-with-resources` se cierra siempre y espera a que acaben todos los coches. |
| `ScheduledExecutorService` | Repite el informe cada segundo sin tener que escribir un bucle con `sleep` ni gestionar el hilo a mano. |
| `AtomicInteger` | Los contadores de coches dentro, esperando y que se han ido los modifican varios hilos a la vez. `incrementAndGet` y `decrementAndGet` son atómicos y no hace falta un cerrojo. |
| `AtomicLong` | La suma de las esperas en milisegundos es un `long` que varios hilos suman a la vez. |
| `ConcurrentHashMap` | Los coches por puerta los actualizan varios hilos. Con `merge` la operación de leer y sumar uno es atómica. |

## Pruebas realizadas

Cada prueba, repetida al menos tres veces.

| Prueba | Resultado esperado | Resultado obtenido |
|---|---|---|
| La simulación con los valores del enunciado | Han aparcado los 20 coches, 10 por cada puerta, y al terminar no queda nadie dentro ni esperando | Han aparcado 20 de 20, `Sur=10, Norte=10`, espera media de unos 490 ms y `dentro 0, esperando 0`. Nunca hay más de 5 coches dentro. |
| Con muchos más coches (`CARS = 100`, `SPACES = 1`, `THREADS = 5`) | Han aparcado los 100 coches, 50 por cada puerta, nunca hay más de 1 coche dentro y al terminar no queda nadie dentro ni esperando | [Completar con lo que salga en vuestra ejecución] |
| Con una sola plaza (`SPACES = 1`) | Los coches entran de uno en uno, la espera media sube mucho y al terminar `dentro 0, esperando 0` | [Completar con lo que salga en vuestra ejecución] |
| Sin semáforo (se quitan `plazas.acquire()` y `plazas.release()`) | Se pierde la exclusión: entran más coches que plazas y el informe muestra `dentro` por encima de 5/5 | [Completar con lo que salga en vuestra ejecución] |

## Depuración

[Completar: captura de IntelliJ IDEA detenido en un punto de ruptura con la política *Thread*, con la pestaña *Threads* abierta, y qué se ha comprobado con ella.]

[Completar: fragmento del volcado de hilos de la simulación en marcha y qué dice de cada grupo de hilos (`main`, `pool-1-thread-1` del informe y `pool-2-thread-N` de los coches).]

[Completar: si habéis encontrado algún error depurando, contadlo.]
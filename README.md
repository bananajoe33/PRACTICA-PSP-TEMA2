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

Cada prueba, repetida al menos tres veces. Solo se cambia la constante indicada y después se deja como estaba.

| Prueba | Resultado esperado | Resultado obtenido |
|---|---|---|
| La simulación con los valores del enunciado | Han aparcado los 20 coches, 10 por cada puerta, y al terminar no queda nadie dentro ni esperando | Han aparcado 20 de 20, `Sur=10, Norte=10`, espera media de unos 500 ms (504, 503 y 505) y `dentro 0, esperando 0`. Nunca hay más de 5 coches dentro. Dura unos 6,3 s. |
| Con muchos más coches (`CARS = 100`) | Han aparcado los 100 coches, 50 por cada puerta, nunca hay más de 5 coches dentro y al terminar no queda nadie dentro ni esperando | Han aparcado 100 de 100, `Sur=50, Norte=50`, espera media de unos 1110 ms (1119, 1105 y 1122) y `dentro 0, esperando 0`. Como mucho 5 dentro. Dura unos 27 s. |
| Con una sola plaza (`SPACES = 1`) | Los coches entran de uno en uno, la espera media sube mucho y al terminar `dentro 0, esperando 0` | Han aparcado 20 de 20, 10 por puerta, espera media de unos 7,7 s (7801, 7739 y 7740 ms) y `dentro 0, esperando 0`. Nunca hay más de 1 dentro y como mucho 9 esperando: con 10 hilos, solo 10 coches pueden estar a la vez en marcha (1 dentro y 9 esperando plaza), y el resto espera en la cola del grupo de hilos. Dura unos 24,6 s. |
| Tantos hilos como plazas (`THREADS = 5`) | Han aparcado los 20 coches y el programa termina solo | Han aparcado 20 de 20, 10 por puerta, `dentro 0, esperando 0`, pero la espera media es 0 ms y nunca hay nadie esperando. Como mucho hay 5 tareas a la vez y siempre tienen plaza: los coches que sobran esperan en la cola del `ExecutorService`, antes de llamar a `enter`, y esa espera no se mide. Dura lo mismo, unos 6,3 s. |
| Sin semáforo (se quitan `plazas.acquire()` y `plazas.release()`) | Se pierde la exclusión: entran más coches que plazas y el informe muestra `dentro` por encima de 5/5 | El informe llega a `dentro 7/5` en las tres ejecuciones y, contando las trazas de entrada y salida, llega a haber 8 coches dentro a la vez. Nadie espera (espera media 0 ms) y termina antes, en unos 5,3 s. El resumen sigue cuadrando (20 de 20, `Sur=10, Norte=10`, `dentro 0, esperando 0`) porque las estadísticas son atómicas: lo que se pierde es el límite de plazas, no los datos. Después se ha vuelto a poner el semáforo. |

Lo que limita cada cosa: el semáforo limita cuántos coches hay **dentro** a la vez (`SPACES`) y el tamaño del grupo limita cuántos coches están **en marcha** a la vez, dentro o esperando plaza (`THREADS`).

## Depuración

### Punto de ruptura con la política *Thread*

Hemos puesto un punto de ruptura en `ParkingLot.enter`, en la línea justo después de `plazas.acquire()`, con la política de suspensión *Thread* (botón derecho sobre el punto → *Suspend: Thread*). Así solo se detiene el hilo que llega al punto y los demás siguen.

![Lista de hilos en la pestaña Threads & Variables](capturas/Pruebas1.png)

![Lista de hilos en la pestaña Threads & Variables (continuación)](capturas/Pruebas2.png)

Lo que hemos comprobado:

- `pool-2-thread-1` a `pool-2-thread-5` están detenidos en el punto de ruptura. Son los cinco primeros coches, que ya han cogido plaza.
- `pool-2-thread-6` a `pool-2-thread-10` están en `WAIT`. Son los coches 6 a 10, que esperan plaza en `plazas.acquire()`, porque las cinco plazas están ocupadas y ningún coche sale.
- `main` está en `WAIT`: ya ha entregado los coches y espera, al cerrar el `try` del grupo de hilos, a que terminen.
- `pool-1-thread-1` es el hilo del informe. No lo para el depurador: espera al siguiente segundo para volver a escribir.

### Volcado de hilos

Lo hemos sacado en otra ejecución, con la simulación en marcha y los coches detenidos en un punto de ruptura en el `sleep` de `visit`. Hemos usado `jps -l` para saber el PID y `jcmd <PID> Thread.print`. Fragmento:

```
"main" #3 ... waiting on condition
   java.lang.Thread.State: TIMED_WAITING (parking)
	at java.util.concurrent.ThreadPoolExecutor.awaitTermination(...)
	at java.util.concurrent.ExecutorService.close(...)
	at ParkingSimulation.main(ParkingSimulation.java:38)

"pool-1-thread-1" #38 ... waiting on condition
   java.lang.Thread.State: TIMED_WAITING (parking)
	at java.util.concurrent.ScheduledThreadPoolExecutor$DelayedWorkQueue.take(...)
	at java.util.concurrent.ThreadPoolExecutor.getTask(...)

"pool-2-thread-1" #39 ... at breakpoint
   java.lang.Thread.State: RUNNABLE
	at ParkingSimulation.visit(ParkingSimulation.java:50)

"pool-2-thread-6" #44 ... waiting on condition
   java.lang.Thread.State: WAITING (parking)
	- parking to wait for  <0x0000000624424980> (a java.util.concurrent.Semaphore$NonfairSync)
	at java.util.concurrent.Semaphore.acquire(...)
	at ParkingLot.enter(ParkingLot.java:25)
	at ParkingSimulation.visit(ParkingSimulation.java:47)
```

Qué hace cada grupo de hilos:

- **`main`** (`TIMED_WAITING`): ha entregado todos los coches y está en `close()` del `ExecutorService`, esperando a que el grupo termine.
- **`pool-1-thread-1`**, el informe (`TIMED_WAITING`): espera en la cola del `ScheduledExecutorService` a que pase el segundo para llamar otra vez a `report`.
- **`pool-2-thread-1` a `5`**, los coches con plaza: están en la línea 50, el `sleep` de `visit`. Salen como `at breakpoint` porque el depurador los tiene parados; sin él estarían en `TIMED_WAITING (sleeping)`.
- **`pool-2-thread-6` a `10`**, los coches sin plaza (`WAITING`): esperan en `Semaphore.acquire()`. Los cinco esperan al mismo objeto (`0x…4980`), porque el semáforo es uno solo y lo comparten todos.
- El resto (`Reference Handler`, `Finalizer`, hilos del recolector de basura y de JDWP) son hilos internos de la JVM y del depurador.

### Error encontrado

[Completar con uno real. Por ejemplo, si os pasó: al juntar las partes, el resumen salía con `Por puerta: {}`, espera media 0 y `dentro 20` al terminar, porque los métodos que actualizan las estadísticas estaban vacíos. Lo vimos en las trazas y se resolvió completándolos con las variables atómicas y `merge`.]

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ParkingSimulation {

    static final int SPACES = 5;
    static final int CARS = 20;
    static final int THREADS = 10;
    static final long ARRIVAL_MS = 200;
    static final int MIN_STAY_MS = 500;
    static final int MAX_STAY_MS = 2000;
    static final String[] GATES = {"Norte", "Sur"};
    static final long START = System.currentTimeMillis();

    public static void main(String[] args) throws InterruptedException {
        ParkingLot lot = new ParkingLot(SPACES);
        Random random = new Random(42);

        try (ScheduledExecutorService informe = Executors.newSingleThreadScheduledExecutor()) {
            informe.scheduleAtFixedRate(() -> report(lot), 1, 1, TimeUnit.SECONDS);

            try (ExecutorService ejecutor = Executors.newFixedThreadPool(THREADS)) {

                for (int i = 1; i <= CARS; i++) {

                    String car = String.format("Coche-%02d", i);
                    String gate = GATES[i % GATES.length];
                    long tiempo = MIN_STAY_MS + random.nextInt(MAX_STAY_MS - MIN_STAY_MS + 1);

                    ejecutor.submit(() -> visit(lot, car, gate, tiempo));
                    Thread.sleep(ARRIVAL_MS);

                }

            }

        }

        printSummary(lot);
    }

    static void visit(ParkingLot lot, String car, String gate, long stayMs) {
        try {
            lot.enter(car, gate);

            try {
                Thread.sleep(stayMs);
            } finally {
                lot.leave(car);
            }
        } catch (InterruptedException e) {
            return;
        }
    }

    static void report(ParkingLot lot) {
        log("INFORME: dentro " + lot.getInside() + "/" + lot.getCapacity() + ", esperando " + lot.getWaiting() + ", se han ido " + lot.getServedCars());
    }

    static void printSummary(ParkingLot lot) {
        long media = lot.getServedCars() == 0 ? 0 : lot.getTotalWaitMs() / lot.getServedCars();
        System.out.println();
        System.out.println("Resumen");
        System.out.println("  Coches que han aparcado: " + lot.getServedCars() + " de " + CARS);
        System.out.println("  Por puerta: " + lot.getCarsByGate());
        System.out.println("  Espera media: " + media + " ms");
        System.out.println("  Al terminar: dentro " + lot.getInside() + ", esperando " + lot.getWaiting());
    }

    static void log(String message) {
        long ms = System.currentTimeMillis() - START;
        System.out.printf("%5d ms  %-16s %s%n", ms, Thread.currentThread().getName(), message);
    }
}
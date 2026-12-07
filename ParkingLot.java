import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 
 * ParkingLot
 * 
 * La clase es segura para los hilos. 
 * Las plazas están controladas por semáforo, así que nunca entran más coches que plazas.
 * Los contadores son atómicos y las puertas van en un ConcurrentHashMap con merge.
 * Todos los campos son final
 * 
 */

public class ParkingLot {

    private final int capacity;
    private final Semaphore plazas;
    private final AtomicInteger inside = new AtomicInteger(0);
    private final AtomicInteger waiting = new AtomicInteger(0);
    private final AtomicInteger servedCars = new AtomicInteger(0);
    private final AtomicLong totalWaitMs = new AtomicLong(0);
    private final ConcurrentHashMap<String, Integer> carsByGate = new ConcurrentHashMap<>();

    public ParkingLot(int capacity) {
        this.capacity = capacity;
        this.plazas = new Semaphore(capacity);
    }

    public void enter(String car, String gate) throws InterruptedException {
        long inicio = System.currentTimeMillis();
        esperaPlaza();
        plazas.acquire();
        long espera = System.currentTimeMillis() - inicio;
        ParkingSimulation.log(car + " entra por la puerta " + gate);
        cocheDentro(gate, espera);
    }

    public void leave(String car) {
        ParkingSimulation.log(car + " sale");
        cocheFuera();
        plazas.release();
    }

    void esperaPlaza() {
        waiting.incrementAndGet();
    }

    void cocheDentro(String gate, long espera) {
        waiting.decrementAndGet();
        inside.incrementAndGet();
        totalWaitMs.addAndGet(espera);
        carsByGate.merge(gate, 1, Integer::sum);
    }

    void cocheFuera() {
        inside.decrementAndGet();
        servedCars.incrementAndGet();
    }

    public int getCapacity() {
        return capacity;
    }

    public int getInside() {
        return inside.get();
    }

    public int getWaiting() {
        return waiting.get();
    }

    public int getServedCars() {
        return servedCars.get();
    }

    public long getTotalWaitMs() {
        return totalWaitMs.get();
    }

    public Map<String, Integer> getCarsByGate() {
        return carsByGate;
    }
}
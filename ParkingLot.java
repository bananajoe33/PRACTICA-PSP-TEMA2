import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class ParkingLot {

    private final int capacity;
    private final Semaphore plazas;
    AtomicInteger inside = new AtomicInteger(0);
    AtomicInteger waiting = new AtomicInteger(0);
    AtomicInteger servedCars = new AtomicInteger(0);
    AtomicLong totalWaitMs = new AtomicLong(0);
    ConcurrentHashMap<String, Integer> carsByGate = new ConcurrentHashMap<>();

    public ParkingLot(int capacity) {
        this.capacity = capacity;
        this.plazas = new Semaphore(capacity);
        //hola
    }

    public void enter(String car, String gate) throws InterruptedException {
        long inicio = System.currentTimeMillis();
        esperaPlaza();
        plazas.acquire();
        long espera = System.currentTimeMillis() - inicio;
        ParkingSimulation.log(car + " entra por la puerta " + gate + " (espera " + espera + " ms)");
        cocheDentro(gate, espera);
        inside.incrementAndGet();
    }

    public void leave(String car) {
        ParkingSimulation.log(car + " sale");
        cocheFuera();
        plazas.release();
        servedCars.incrementAndGet();
    }

    void esperaPlaza() {
    }

    void cocheDentro(String gate, long espera) {
    }

    void cocheFuera() {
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
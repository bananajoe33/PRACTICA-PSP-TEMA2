import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class ParkingLot {

    private final int capacity;
    private final Semaphore plazas;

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
    }

    public void leave(String car) {
        ParkingSimulation.log(car + " sale");
        cocheFuera();
        plazas.release();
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
        return 0;
    }

    public int getWaiting() {
        return 0;
    }

    public int getServedCars() {
        return 0;
    }

    public long getTotalWaitMs() {
        return 0;
    }

    public Map<String, Integer> getCarsByGate() {
        return Map.of();
    }
}
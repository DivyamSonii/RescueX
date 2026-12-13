import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// Sends ambulances to pending calls using multiple threads
public class DispatchCenter {

    private static final int THREADS = 3;

    private final RescueDAO dao;

    // Thread-safe queue that always gives the most critical call first
    private final PriorityBlockingQueue<EmergencyCall> queue = new PriorityBlockingQueue<>();

    // Thread-safe counter
    private final AtomicInteger completed = new AtomicInteger();

    public DispatchCenter(RescueDAO dao) {
        this.dao = dao;
    }

    public void dispatchAll() throws SQLException, InterruptedException {
        queue.clear();
        completed.set(0);
        queue.addAll(dao.getPendingCalls());

        if (queue.isEmpty()) {
            System.out.println("No pending calls.");
            return;
        }
        int total = queue.size();

        // Thread pool: 3 workers handle calls at the same time
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        for (int i = 0; i < THREADS; i++) {
            pool.submit(this::work);
        }
        pool.shutdown();                          // no new tasks
        pool.awaitTermination(5, TimeUnit.MINUTES);   // wait for workers to finish

        System.out.println("\nCompleted " + completed.get() + " of " + total + " calls.");
        if (completed.get() < total) {
            System.out.println("Remaining calls are still PENDING (no free ambulance or bed).");
        }
    }

    // Work done by each thread
    private void work() {
        try {
            Trip trip;
            while ((trip = assignNext()) != null) {
                int callId = trip.call.getId();
                int ambulanceId = trip.ambulance.getId();
                String vehicle = trip.ambulance.getVehicleNo();

                Thread.sleep(2000);   // travelling to the patient
                dao.setAmbulanceStatus(ambulanceId, "BUSY");
                System.out.println(vehicle + " picked up " + trip.call.getPatientName());

                Thread.sleep(2000);   // travelling to the hospital
                dao.completeCall(callId);
                dao.setAmbulanceStatus(ambulanceId, "AVAILABLE");
                completed.incrementAndGet();
                System.out.println(vehicle + " reached " + trip.hospital.getName() + " and is free again");
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // synchronized: only one thread at a time can book, so two threads
    // can never get the same ambulance or the same last bed
    private synchronized Trip assignNext() throws SQLException {
        if (queue.isEmpty()) {
            return null;
        }
        Ambulance ambulance = dao.findFreeAmbulance();
        if (ambulance == null) {
            return null;
        }
        EmergencyCall call = queue.peek();   // look at the highest priority call
        Hospital hospital = selectHospital(call);
        if (hospital == null) {
            return null;                     // every hospital is full
        }
        queue.poll();                        // now remove it from the queue
        dao.assign(call.getId(), ambulance.getId(), hospital.getId());

        System.out.println("[Severity " + call.getSeverity() + "] " + ambulance.getType()
                + " ambulance " + ambulance.getVehicleNo() + " (" + ambulance.getEquipment()
                + ") sent to " + call.getPatientName() + " at " + call.getLocation());
        return new Trip(call, ambulance, hospital);
    }

    // The patient's chosen hospital if it has a bed, otherwise the nearest one with a bed
    private Hospital selectHospital(EmergencyCall call) throws SQLException {
        if (call.getHospitalId() == 0) {
            return dao.findNearestHospital(call.getLocation());   // no choice was made
        }
        Hospital chosen = dao.findHospitalById(call.getHospitalId());
        if (chosen.getAvailableBeds() > 0) {
            return chosen;
        }
        Hospital other = dao.findNearestHospital(call.getLocation());   // chosen one is full
        if (other != null) {
            System.out.println(chosen.getName() + " is full. " + call.getPatientName()
                    + " will be taken to " + other.getName());
        }
        return other;
    }

    // Small class to keep the three related objects together
    private static class Trip {
        private final EmergencyCall call;
        private final Ambulance ambulance;
        private final Hospital hospital;

        Trip(EmergencyCall call, Ambulance ambulance, Hospital hospital) {
            this.call = call;
            this.ambulance = ambulance;
            this.hospital = hospital;
        }
    }
}

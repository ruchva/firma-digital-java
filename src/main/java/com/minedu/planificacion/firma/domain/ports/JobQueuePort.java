package com.minedu.planificacion.firma.domain.ports;

public interface JobQueuePort {
    String enqueue(String type, Object payload);
}

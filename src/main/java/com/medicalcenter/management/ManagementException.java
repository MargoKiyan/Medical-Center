package com.medicalcenter.management;

public class ManagementException extends RuntimeException {
    private final int status;
    public ManagementException(int status, String message) { super(message); this.status=status; }
    public int status() { return status; }
    public static ManagementException missing() { return new ManagementException(404,"Запис не знайдено"); }
    public static ManagementException conflict(String message) { return new ManagementException(409,message); }
}

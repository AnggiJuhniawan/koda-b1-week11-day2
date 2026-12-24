package com.koda.kodastore.reservation.exception;

public class ExtensionNotFoundException extends RuntimeException {
    public ExtensionNotFoundException() {
        super("Pengajuan perpanjangan tidak ditemukan");
    }
}

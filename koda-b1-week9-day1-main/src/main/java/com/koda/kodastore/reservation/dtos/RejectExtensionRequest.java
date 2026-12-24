package com.koda.kodastore.reservation.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectExtensionRequest(
        @NotBlank(message = "Alasan pengajuan wajib diisi") @Size(max = 255) String reason) {

}

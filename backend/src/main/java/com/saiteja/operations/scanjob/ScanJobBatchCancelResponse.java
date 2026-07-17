package com.saiteja.operations.scanjob;

import java.util.List;

public record ScanJobBatchCancelResponse(
    int cancelledCount,
    List<Long> jobIds
) {
}

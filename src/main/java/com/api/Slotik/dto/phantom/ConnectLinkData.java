package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ConnectLinkData {
    private String connectUrl;
    private String logId;
}

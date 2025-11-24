package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ConnectLinkRequest {
    private String uid;
    private String redirectUrl;
}

package com.massagereservation.backend.util;

import com.massagereservation.backend.enums.CatalogType;
import jakarta.servlet.http.HttpServletRequest;

public class FunctionUtilsMessageRervation {

  public static boolean existsCatalogType(String type) {
    for (CatalogType ct : CatalogType.values()) {
      if (ct.name().equals(type)) {
        return true;
      }
    }
    return false;
  }

  public static String getClientIp(HttpServletRequest request) {
    String ipAddress = request.getHeader("X-Forwarded-For");

    if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
      ipAddress = request.getHeader("Proxy-Client-IP");
    }
    if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
      ipAddress = request.getHeader("WL-Proxy-Client-IP");
    }
    if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
      ipAddress = request.getRemoteAddr();
    } else {
      ipAddress = ipAddress.split(",")[0].trim();
    }

    if ("0:0:0:0:0:0:0:1".equals(ipAddress)) {
      ipAddress = "127.0.0.1";
    }

    return ipAddress;
  }
}

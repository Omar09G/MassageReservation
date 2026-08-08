package com.massagereservation.backend.util;

import com.massagereservation.backend.enums.CatalogType;

public class FunctionUtilsMessageRervation {


    public static boolean existsCatalogType(String type) {
        for (CatalogType ct : CatalogType.values()) {
            if (ct.name().equals(type)) {
                return true;
            }
        }
        return false;
    }


}

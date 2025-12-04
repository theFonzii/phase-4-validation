package com.example.dms_project_phase_3_real;

import java.util.Collection;

/**
 * Service class for the custom feature:
 * calculating backpack value and total weight.
 */
public class BackpackService {

    /**
     * Calculates the total GE value for selected items.
     */
    public int calculateTotalValue(Collection<RunescapeItem> items) {
        return items.stream()
                .mapToInt(RunescapeItem::getGePrice)
                .sum();
    }

    /**
     * Calculates the total weight in kg for selected items.
     */
    public double calculateTotalWeight(Collection<RunescapeItem> items) {
        return items.stream()
                .mapToDouble(RunescapeItem::getWeightKg)
                .sum();
    }
}

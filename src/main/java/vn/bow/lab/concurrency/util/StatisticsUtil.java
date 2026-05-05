package vn.bow.lab.concurrency.util;

import java.util.List;

public class StatisticsUtil {
    
    public static long getPercentile(List<Long> sorted, double percentile) {
        int index = (int) Math.ceil(percentile * sorted.size()) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }
}

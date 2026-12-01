package com.ops.modelhub;

import java.math.BigDecimal;

public interface ModelScoreProjection {
    String getModelName();
    long getRunCount();
    Double getAverageScore();
    BigDecimal getAverageCost();
    Double getAverageDurationMs();
    Double getWinRate();
}

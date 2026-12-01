package com.ops.qc;

import java.util.List;

public record QcResult(boolean compliant, double humanScore, double duplicateRatio, List<String> findings) {
}

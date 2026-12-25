package org.reactome.server.analysis.core.data;

/**
 * Reads an {@code analysis.bin} as the service loads one and writes it back, with the classes on the class path.
 *
 * <p>{@code src/test/fixtures/analysis-74e3ffe-round-trip.bin} is {@code analysis-74e3ffe.bin} read and written back
 * by analysis-core {@code 74e3ffe}: this class, compiled against that commit's classes, run with the two paths.
 */
public final class CompatibilityRoundTrip {

    private CompatibilityRoundTrip() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("usage: CompatibilityRoundTrip <in> <out>");
        AnalysisDataUtils.kryoSerialisation(AnalysisDataUtils.getDataContainer(args[0]), args[1]);
    }
}

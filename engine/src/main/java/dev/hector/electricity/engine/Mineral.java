package dev.hector.electricity.engine;

public record Mineral(
        String id,
        String name,
        int minY,
        int maxY,
        int peakMinY,
        int peakMaxY,
        String note
) {
    public String depthLine() {
        return name + " generates from Y " + minY + " to Y " + maxY
                + ", most often from Y " + peakMinY + " to Y " + peakMaxY + ". " + note;
    }
}

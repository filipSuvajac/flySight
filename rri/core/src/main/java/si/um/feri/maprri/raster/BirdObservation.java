package si.um.feri.maprri.raster;

final class BirdObservation {
    final String speciesName;
    final String locationName;
    final String eventDate;
    final int observedCount;
    final double latitude;
    final double longitude;

    BirdObservation(String speciesName, String locationName, String eventDate,
                    int observedCount, double latitude, double longitude) {
        this.speciesName = speciesName;
        this.locationName = locationName;
        this.eventDate = eventDate;
        this.observedCount = observedCount;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}

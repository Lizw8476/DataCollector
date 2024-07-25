package com.streamsets.pipeline.lib.googlecloud;

import com.streamsets.pipeline.api.Label;

public enum GoogleCloudRegion implements Label {
   US_WEST_1("us-west1"),
   US_WEST_2("us-west2"),
   US_WEST_3("us-west3"),
   US_EAST_1("us-east1"),
   US_EAST_4("us-east4"),
   US_CENTRAL_1("us-central1"),
   ASIA_EAST_1("asia-east1"),
   ASIA_EAST_2("asia-east2"),
   ASIA_NORTH_EAST_1("asia-northeast1"),
   ASIA_NORTH_EAST_2("asia-northeast2"),
   ASIA_NORTH_EAST_3("asia-northeast3"),
   ASIA_SOUTH_1("asia-south1"),
   ASIA_SOUTH_2("asia-south2"),
   ASIA_SOUTH_EAST_1("asia-southeast1"),
   ASIA_SOUTH_EAST_2("asia-southeast2"),
   AUSTRALIA_SOUTH_EAST_1("australia-southeast1"),
   AUSTRALIA_SOUTH_EAST_2("australia-southeast2"),
   EUROPE_CENTRAL_2("europe-central2"),
   EUROPE_NORTH_1("europe-north1"),
   EUROPE_WEST_1("europe-west1"),
   EUROPE_WEST_2("europe-west2"),
   EUROPE_WEST_3("europe-west3"),
   EUROPE_WEST_4("europe-west4"),
   EUROPE_WEST_6("europe-west6"),
   NORTH_AMERICA_NORTH_EAST_1("northamerica-northeast1"),
   NORTH_AMERICA_NORTH_EAST_2("northamerica-northeast2"),
   SOUTH_AMERICA_EAST_1("southamerica-east1"),
   CUSTOM("Custom");

   private final String label;

   private GoogleCloudRegion(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static GoogleCloudRegion[] $values() {
      return new GoogleCloudRegion[]{US_WEST_1, US_WEST_2, US_WEST_3, US_EAST_1, US_EAST_4, US_CENTRAL_1, ASIA_EAST_1, ASIA_EAST_2, ASIA_NORTH_EAST_1, ASIA_NORTH_EAST_2, ASIA_NORTH_EAST_3, ASIA_SOUTH_1, ASIA_SOUTH_2, ASIA_SOUTH_EAST_1, ASIA_SOUTH_EAST_2, AUSTRALIA_SOUTH_EAST_1, AUSTRALIA_SOUTH_EAST_2, EUROPE_CENTRAL_2, EUROPE_NORTH_1, EUROPE_WEST_1, EUROPE_WEST_2, EUROPE_WEST_3, EUROPE_WEST_4, EUROPE_WEST_6, NORTH_AMERICA_NORTH_EAST_1, NORTH_AMERICA_NORTH_EAST_2, SOUTH_AMERICA_EAST_1, CUSTOM};
   }
}

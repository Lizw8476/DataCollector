package com.streamsets.pipeline.stage.lib.aws;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AwsRegion implements Label {
   US_EAST_1("US East (N. Virginia) us-east-1"),
   US_EAST_2("US East (Ohio) us-east-2"),
   US_WEST_1("US West (N. California) us-west-1"),
   US_WEST_2("US West (Oregon) us-west-2"),
   US_GOV_EAST_1("AWS GovCloud (US-East) us-gov-east-1"),
   US_GOV_WEST_1("AWS GovCloud (US-West) us-gov-west-1"),
   AF_SOUTH_1("Africa (Cape Town) af-south-1"),
   AP_EAST_1("Asia Pacific (Hong Kong) ap-east-1"),
   AP_NORTHEAST_1("Asia Pacific (Tokyo) ap-northeast-1"),
   AP_NORTHEAST_2("Asia Pacific (Seoul) ap-northeast-2"),
   AP_NORTHEAST_3("Asia Pacific (Osaka-Local) ap-northeast-3"),
   AP_SOUTH_1("Asia Pacific (Mumbai) ap-south-1"),
   AP_SOUTH_2("Asia Pacific (Hyderabad) ap-south-2"),
   AP_SOUTHEAST_1("Asia Pacific (Singapore) ap-southeast-1"),
   AP_SOUTHEAST_2("Asia Pacific (Sydney) ap-southeast-2"),
   AP_SOUTHEAST_3("Asia Pacific (Jakarta) ap-southeast-3"),
   CA_CENTRAL_1("Canada (Central) ca-central-1"),
   CN_NORTH_1("China (Beijing) cn-north-1"),
   CN_NORTHWEST_1("China (Ningxia) cn-northwest-1"),
   EU_CENTRAL_1("EU (Frankfurt) eu-central-1"),
   EU_CENTRAL_2("EU (Zurich) eu-central-2"),
   EU_SOUTH_1("Europe (Milan) eu-south-1"),
   EU_SOUTH_2("Europe (Spain) eu-south-2"),
   EU_NORTH_1("Europe (Stockholm) eu-north-1"),
   EU_WEST_1("EU (Ireland) eu-west-1"),
   EU_WEST_2("EU (London) eu-west-2"),
   EU_WEST_3("EU (Paris) eu-west-3"),
   ME_CENTRAL_1("Middle East (UAE) me-central-1"),
   ME_SOUTH_1("Middle East (Bahrain) me-south-1"),
   SA_EAST_1("South America (São Paulo) sa-east-1"),
   OTHER("Other - specify");

   private final String label;

   private AwsRegion(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public String getId() {
      return this.name().toLowerCase().replace('_', '-');
   }

   // $FF: synthetic method
   private static AwsRegion[] $values() {
      return new AwsRegion[]{US_EAST_1, US_EAST_2, US_WEST_1, US_WEST_2, US_GOV_EAST_1, US_GOV_WEST_1, AF_SOUTH_1, AP_EAST_1, AP_NORTHEAST_1, AP_NORTHEAST_2, AP_NORTHEAST_3, AP_SOUTH_1, AP_SOUTH_2, AP_SOUTHEAST_1, AP_SOUTHEAST_2, AP_SOUTHEAST_3, CA_CENTRAL_1, CN_NORTH_1, CN_NORTHWEST_1, EU_CENTRAL_1, EU_CENTRAL_2, EU_SOUTH_1, EU_SOUTH_2, EU_NORTH_1, EU_WEST_1, EU_WEST_2, EU_WEST_3, ME_CENTRAL_1, ME_SOUTH_1, SA_EAST_1, OTHER};
   }
}

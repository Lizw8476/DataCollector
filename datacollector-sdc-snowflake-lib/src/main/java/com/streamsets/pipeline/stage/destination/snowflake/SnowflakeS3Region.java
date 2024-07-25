package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SnowflakeS3Region implements Label {
   AWS_US_WEST_2("AWS - US West (Oregon) (us-west-2)", ""),
   AWS_US_EAST_2("AWS - US East (Ohio) (us-east-2)", "us-east-2.aws"),
   AWS_US_EAST_1("AWS - US East (N. Virginia) (us-east-1)", "us-east-1"),
   AWS_CA_CENTRAL_1("AWS - Canada (Central) (ca-central-1)", "ca-central-1.aws"),
   AWS_US_GOV_WEST_1("AWS - US Gov West (us-gov-west-1)", "us-gov-west-1.aws"),
   AWS_US_EAST_1_GOV("AWS - US East (Commercial Gov - N. Virginia) (us-east-1-gov)", "us-east-1-gov.aws"),
   AWS_EU_WEST_1("AWS - EU (Ireland) (eu-west-1)", "eu-west-1"),
   AWS_EU_WEST_2("AWS - Europe (London) (eu-west-2)", "eu-west-2.aws"),
   AWS_EU_CENTRAL_1("AWS - EU (Frankfurt) (eu-central-1)", "eu-central-1"),
   AWS_EU_NORTH_1("AWS - EU (Stockholm) (eu-north-1)", "eu-north-1"),
   AWS_AP_NORTHEAST_1("AWS - Asia Pacific (Tokyo) (ap-northeast-1)", "ap-northeast-1.aws"),
   AWS_AP_NORTHEAST_2("AWS - Asia Pacific (Seoul) (ap-northeast-2)", "ap-northeast-2.aws"),
   AWS_AP_SOUTH_1("AWS - Asia Pacific (Mumbai) (ap-south-1)", "ap-south-1.aws"),
   AWS_AP_SOUTHEAST_1("AWS - Asia Pacific (Singapore) (ap-southeast-1)", "ap-southeast-1"),
   AWS_AP_SOUTHEAST_2("AWS - Asia Pacific (Sydney) (ap-southeast-2)", "ap-southeast-2"),
   SAME_AS_SNOWFLAKE("Same as Snowflake", ""),
   OTHER("Other - specify", "");

   private final String label;
   private final String locator;

   private SnowflakeS3Region(String label, String locator) {
      this.label = label;
      this.locator = locator;
   }

   public String getLabel() {
      return this.label;
   }

   public String getRegionId() {
      return this.locator;
   }

   // $FF: synthetic method
   private static SnowflakeS3Region[] $values() {
      return new SnowflakeS3Region[]{AWS_US_WEST_2, AWS_US_EAST_2, AWS_US_EAST_1, AWS_CA_CENTRAL_1, AWS_US_GOV_WEST_1, AWS_US_EAST_1_GOV, AWS_EU_WEST_1, AWS_EU_WEST_2, AWS_EU_CENTRAL_1, AWS_EU_NORTH_1, AWS_AP_NORTHEAST_1, AWS_AP_NORTHEAST_2, AWS_AP_SOUTH_1, AWS_AP_SOUTHEAST_1, AWS_AP_SOUTHEAST_2, SAME_AS_SNOWFLAKE, OTHER};
   }
}

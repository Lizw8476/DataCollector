package com.streamsets.pipeline.lib.connection.snowflake;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SnowflakeRegion implements Label {
   AWS_US_WEST_2("AWS - US West (Oregon) (us-west-2)", "aws-us-west-2", ""),
   AWS_US_EAST_2("AWS - US East (Ohio) (us-east-2)", "aws-us-east-2", "us-east-2.aws"),
   AWS_US_EAST_1("AWS - US East (N. Virginia) (us-east-1)", "aws-us-east-1", "us-east-1"),
   AWS_CA_CENTRAL_1("AWS - Canada (Central) (ca-central-1)", "aws-ca-central-1", "ca-central-1.aws"),
   AWS_SA_EAST_1("AWS - South America (Sao Paulo) (sa-east-1)", "aws-sa-east-1", "sa-east-1.aws"),
   AWS_US_GOV_WEST_1("AWS - US Gov West (us-gov-west-1)", "aws-us-gov-west-1", "us-gov-west-1.aws"),
   AWS_US_EAST_1_GOV("AWS - US East (Commercial Gov - N. Virginia) (us-east-1-gov)", "aws-us-east-1-gov", "us-east-1-gov.aws"),
   AWS_EU_WEST_1("AWS - EU (Ireland) (eu-west-1)", "aws-eu-west-1", "eu-west-1"),
   AWS_EU_WEST_2("AWS - Europe (London) (eu-west-2)", "aws-eu-west-2", "eu-west-2.aws"),
   AWS_EU_WEST_3("AWS - EU (Paris) (eu-west-3)", "aws-eu-west-3", "eu-west-3.aws"),
   AWS_EU_CENTRAL_1("AWS - EU (Frankfurt) (eu-central-1)", "aws-eu-central-1", "eu-central-1"),
   AWS_EU_NORTH_1("AWS - EU (Stockholm) (eu-north-1)", "aws-eu-north-1", "eu-north-1"),
   AWS_AP_NORTHEAST_1("AWS - Asia Pacific (Tokyo) (ap-northeast-1)", "aws-ap-northeast-1", "ap-northeast-1.aws"),
   AWS_AP_NORTHEAST_2("AWS - Asia Pacific (Seoul) (ap-northeast-2)", "aws-ap-northeast-2", "ap-northeast-2.aws"),
   AWS_AP_NORTHEAST_3("AWS - Asia Pacific (Osaka) (ap-northeast-3)", "aws-ap-northeast-3", "ap-northeast-3.aws"),
   AWS_AP_SOUTH_1("AWS - Asia Pacific (Mumbai) (ap-south-1)", "aws-ap-south-1", "ap-south-1.aws"),
   AWS_AP_SOUTHEAST_1("AWS - Asia Pacific (Singapore) (ap-southeast-1)", "aws-ap-southeast-1", "ap-southeast-1"),
   AWS_AP_SOUTHEAST_2("AWS - Asia Pacific (Sydney) (ap-southeast-2)", "aws-ap-southeast-2", "ap-southeast-2"),
   AZURE_WEST_US_2("Microsoft Azure West US 2 (Washington) (west-us-2)", "azure-westus2", "west-us-2.azure"),
   AZURE_CENTRAL_US("Microsoft Azure Central US (Iowa) (central-us)", "azure-centralus", "central-us.azure"),
   AZURE_SOUTH_CENTRAL_US("Microsoft Azure South Central US (Texas) (south-central-us)", "azure-southcentralus", "south-central-us.azure"),
   AZURE_EAST_US_2("Microsoft Azure East US 2 (Virginia) (east-us-2)", "azure-eastus2", "east-us-2.azure"),
   AZURE_CANADA_CENTRAL("Microsoft Azure Canada Central (Toronto) (canada-central)", "azure-canadacentral", "canada-central.azure"),
   AZURE_US_GOV_VIRGINIA("Microsoft Azure US Gov Virginia (us-gov-virginia)", "azure-usgovvirginia", "us-gov-virginia.azure"),
   AZURE_UK_SOUTH("Microsoft Azure UK South (London) (uk-south)", "azure-uksouth", "uk-south.azure"),
   AZURE_NORTH_EUROPE("Microsoft Azure North Europe (Ireland) (north-europe)", "azure-northeurope", "north-europe.azure"),
   AZURE_WEST_EUROPE("Microsoft Azure West Europe (Netherlands) (west-europe)", "azure-westeurope", "west-europe.azure"),
   AZURE_SWITZERLAND_NORTH("Microsoft Azure Switzerland North (Zurich) (switzerland-north)", "azure-switzerlandnorth", "switzerland-north.azure"),
   AZURE_UAE_NORTH("Microsoft Azure UAE North (Dubai) (uae-north)", "azure-uaenorth", "uae-north.azure"),
   AZURE_CENTRAL_INDIA("Microsoft Azure Central India (Pune) (central-india)", "azure-centralindia", "central-india.azure"),
   AZURE_JAPAN_EAST("Microsoft Azure Japan East (Tokyo) (japan-east)", "azure-japaneast", "japan-east.azure"),
   AZURE_AUSTRALIA_EAST("Microsoft Azure Australia East (australia-east)", "azure-australiaeast", "australia-east.azure"),
   AZURE_SOUTHEAST_ASIA("Microsoft Azure Southeast Asia (southeast-asia)", "azure-southeastasia", "southeast-asia.azure"),
   GCP_US_CENTRAL1("GCP - US Central1 (Iowa) (us-central1)", "gcp-us-central1", "us-central1.gcp"),
   GCP_US_EAST4("GCP - US East4 (N. Virginia) (us-east4)", "gcp-us-east4", "us-east4.gcp"),
   GCP_EUROPE_WEST2("GCP - Europe West2 (London) (europe-west2)", "gcp-europe-west2", "europe-west2.gcp"),
   GCP_EUROPE_WEST4("GCP - Europe West4 (Netherlands) (europe-west4)", "gcp-europe-west4", "europe-west4.gcp"),
   OTHER("Other - specify", "", "");

   private final String label;
   private final String preferredLocator;
   private final String legacyLocator;

   private SnowflakeRegion(String label, String preferredLocator, String legacyLocator) {
      this.label = label;
      this.preferredLocator = preferredLocator;
      this.legacyLocator = legacyLocator;
   }

   public String getLabel() {
      return this.label;
   }

   public String getPreferredLocator() {
      return this.preferredLocator;
   }

   public String getLegacyLocator() {
      return this.legacyLocator;
   }

   // $FF: synthetic method
   private static SnowflakeRegion[] $values() {
      return new SnowflakeRegion[]{AWS_US_WEST_2, AWS_US_EAST_2, AWS_US_EAST_1, AWS_CA_CENTRAL_1, AWS_SA_EAST_1, AWS_US_GOV_WEST_1, AWS_US_EAST_1_GOV, AWS_EU_WEST_1, AWS_EU_WEST_2, AWS_EU_WEST_3, AWS_EU_CENTRAL_1, AWS_EU_NORTH_1, AWS_AP_NORTHEAST_1, AWS_AP_NORTHEAST_2, AWS_AP_NORTHEAST_3, AWS_AP_SOUTH_1, AWS_AP_SOUTHEAST_1, AWS_AP_SOUTHEAST_2, AZURE_WEST_US_2, AZURE_CENTRAL_US, AZURE_SOUTH_CENTRAL_US, AZURE_EAST_US_2, AZURE_CANADA_CENTRAL, AZURE_US_GOV_VIRGINIA, AZURE_UK_SOUTH, AZURE_NORTH_EUROPE, AZURE_WEST_EUROPE, AZURE_SWITZERLAND_NORTH, AZURE_UAE_NORTH, AZURE_CENTRAL_INDIA, AZURE_JAPAN_EAST, AZURE_AUSTRALIA_EAST, AZURE_SOUTHEAST_ASIA, GCP_US_CENTRAL1, GCP_US_EAST4, GCP_EUROPE_WEST2, GCP_EUROPE_WEST4, OTHER};
   }
}

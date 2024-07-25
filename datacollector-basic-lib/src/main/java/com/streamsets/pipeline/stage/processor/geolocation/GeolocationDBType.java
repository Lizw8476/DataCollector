package com.streamsets.pipeline.stage.processor.geolocation;

import java.util.Arrays;
import java.util.List;

public enum GeolocationDBType {
   CITY(new GeolocationField[]{GeolocationField.CITY_NAME, GeolocationField.COUNTRY_ISO_CODE, GeolocationField.COUNTRY_NAME, GeolocationField.LATITUDE, GeolocationField.LONGITUDE, GeolocationField.CITY_FULL_JSON}),
   COUNTRY(new GeolocationField[]{GeolocationField.COUNTRY_NAME, GeolocationField.COUNTRY_ISO_CODE, GeolocationField.COUNTRY_FULL_JSON}),
   CONNECTION_TYPE(new GeolocationField[]{GeolocationField.CONNECTION_TYPE, GeolocationField.CONNECTION_TYPE_FULL_JSON}),
   DOMAIN(new GeolocationField[]{GeolocationField.DOMAIN, GeolocationField.DOMAIN_FULL_JSON}),
   ANONYMOUS_IP(new GeolocationField[]{GeolocationField.IS_ANONYMOUS, GeolocationField.IS_ANONYMOUS_VPN, GeolocationField.IS_HOSTING_PROVIDER, GeolocationField.IS_PUBLIC_PROXY, GeolocationField.IS_TOR_EXIT_NODE, GeolocationField.ANONYMOUS_IP_FULL_JSON}),
   ISP(new GeolocationField[]{GeolocationField.ISP, GeolocationField.ISP_FULL_JSON});

   List supportedFields;

   private GeolocationDBType(GeolocationField... fields) {
      this.supportedFields = Arrays.asList(fields);
      GeolocationField[] var4 = fields;
      int var5 = fields.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         GeolocationField field = var4[var6];
         field.addSupportedDatabase(this);
      }

   }

   // $FF: synthetic method
   private static GeolocationDBType[] $values() {
      return new GeolocationDBType[]{CITY, COUNTRY, CONNECTION_TYPE, DOMAIN, ANONYMOUS_IP, ISP};
   }
}

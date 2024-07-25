package com.streamsets.pipeline.stage.processor.geolocation;

import com.google.api.client.util.Lists;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import java.util.List;

public enum GeolocationField {
   COUNTRY_NAME(Type.STRING),
   COUNTRY_ISO_CODE(Type.STRING),
   CITY_NAME(Type.STRING),
   LONGITUDE(Type.DOUBLE),
   LATITUDE(Type.DOUBLE),
   COUNTRY_FULL_JSON(Type.STRING),
   CITY_FULL_JSON(Type.STRING),
   IS_ANONYMOUS(Type.BOOLEAN),
   IS_ANONYMOUS_VPN(Type.BOOLEAN),
   IS_HOSTING_PROVIDER(Type.BOOLEAN),
   IS_PUBLIC_PROXY(Type.BOOLEAN),
   IS_TOR_EXIT_NODE(Type.BOOLEAN),
   ANONYMOUS_IP_FULL_JSON(Type.STRING),
   DOMAIN(Type.STRING),
   DOMAIN_FULL_JSON(Type.STRING),
   CONNECTION_TYPE(Type.STRING),
   CONNECTION_TYPE_FULL_JSON(Type.STRING),
   AUTONOMOUS_SYSTEM_NUMBER(Type.INTEGER),
   AUTONOMOUS_SYSTEM_ORG(Type.STRING),
   ISP(Type.STRING),
   ORGANIZATION(Type.STRING),
   ISP_FULL_JSON(Type.STRING);

   List supportedDbTypes = Lists.newArrayList();
   Field.Type fieldType;

   private GeolocationField(Field.Type fieldType) {
      this.fieldType = fieldType;
   }

   void addSupportedDatabase(GeolocationDBType dbType) {
      this.supportedDbTypes.add(dbType);
   }

   // $FF: synthetic method
   private static GeolocationField[] $values() {
      return new GeolocationField[]{COUNTRY_NAME, COUNTRY_ISO_CODE, CITY_NAME, LONGITUDE, LATITUDE, COUNTRY_FULL_JSON, CITY_FULL_JSON, IS_ANONYMOUS, IS_ANONYMOUS_VPN, IS_HOSTING_PROVIDER, IS_PUBLIC_PROXY, IS_TOR_EXIT_NODE, ANONYMOUS_IP_FULL_JSON, DOMAIN, DOMAIN_FULL_JSON, CONNECTION_TYPE, CONNECTION_TYPE_FULL_JSON, AUTONOMOUS_SYSTEM_NUMBER, AUTONOMOUS_SYSTEM_ORG, ISP, ORGANIZATION, ISP_FULL_JSON};
   }
}

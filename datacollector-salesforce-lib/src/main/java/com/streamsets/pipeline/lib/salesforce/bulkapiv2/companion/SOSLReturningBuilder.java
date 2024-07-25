package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import java.util.HashMap;
import java.util.Locale;

public class SOSLReturningBuilder {
   private final HashMap properties = new HashMap();

   public static SOSLReturningBuilder getInstanceWithObjectName(String name) {
      SOSLReturningBuilder instance = new SOSLReturningBuilder();
      instance.objectName(name);
      instance.limit(0);
      return instance;
   }

   private SOSLReturningBuilder() {
   }

   public SOSLReturningBuilder fields(String fields) {
      this.properties.put("fields", fields);
      return this;
   }

   public SOSLReturningBuilder where(String where) {
      this.properties.put("where", where);
      return this;
   }

   public SOSLReturningBuilder orderBy(String orderBy) {
      this.properties.put("orderBy", orderBy);
      return this;
   }

   public SOSLReturningBuilder limit(Integer limit) {
      this.properties.put("limit", limit);
      return this;
   }

   public SOSLReturningBuilder withNetwork(String networkId) {
      this.properties.put("withNetwork", networkId);
      return this;
   }

   public String build() {
      StringBuilder query = new StringBuilder();
      String objectName = (String)this.properties.get("objectName");
      if (objectName != null && objectName.length() != 0) {
         query.append(" ");
         query.append(objectName);
         String fields = (String)this.properties.get("fields");
         if (fields != null && fields.length() > 0) {
            query.append(String.format("(%s", fields));
            String where = (String)this.properties.get("where");
            if (where != null && where.length() > 0) {
               query.append(" where ");
               query.append(where);
            }

            String orderBy = (String)this.properties.get("orderBy");
            if (orderBy != null && orderBy.length() > 0) {
               query.append(" order by ");
               query.append(orderBy);
            }

            String withNetwork = (String)this.properties.get("withNetwork");
            if (withNetwork != null && withNetwork.length() > 0) {
               query.append(" with network = ");
               query.append(withNetwork);
            }

            Integer limit = (Integer)this.properties.get("limit");
            if (limit != null && limit > 0) {
               query.append(" limit ");
               query.append(String.format(Locale.US, "%d", limit));
            }

            query.append(")");
         }

         return query.toString();
      } else {
         return null;
      }
   }

   private SOSLReturningBuilder objectName(String name) {
      this.properties.put("objectName", name);
      return this;
   }
}

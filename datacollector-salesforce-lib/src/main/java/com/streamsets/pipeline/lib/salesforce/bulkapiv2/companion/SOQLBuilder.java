package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class SOQLBuilder {
   private static final String DEFAULT_ENCODING = "UTF-8";
   private final HashMap properties = new HashMap();

   public static SOQLBuilder getInstanceWithFields(String fields) {
      SOQLBuilder instance = new SOQLBuilder();
      instance.fields(fields);
      instance.limit(0);
      instance.offset(0);
      return instance;
   }

   public static SOQLBuilder getInstanceWithFields(String... fields) {
      return getInstanceWithFields(String.join(", ", fields));
   }

   public static SOQLBuilder getInstanceWithFields(List fields) {
      return getInstanceWithFields(String.join(", ", fields));
   }

   private SOQLBuilder() {
   }

   public SOQLBuilder from(String from) {
      this.properties.put("from", from);
      return this;
   }

   public SOQLBuilder where(String where) {
      this.properties.put("where", where);
      return this;
   }

   public SOQLBuilder with(String with) {
      this.properties.put("with", with);
      return this;
   }

   public SOQLBuilder groupBy(String groupBy) {
      this.properties.put("groupBy", groupBy);
      return this;
   }

   public SOQLBuilder having(String having) {
      this.properties.put("having", having);
      return this;
   }

   public SOQLBuilder orderBy(String orderBy) {
      this.properties.put("orderBy", orderBy);
      return this;
   }

   public SOQLBuilder limit(Integer limit) {
      this.properties.put("limit", limit);
      return this;
   }

   public SOQLBuilder offset(Integer offset) {
      this.properties.put("offset", offset);
      return this;
   }

   public String buildAndEncode() throws UnsupportedEncodingException {
      return URLEncoder.encode(this.build(), "UTF-8");
   }

   public String buildAndEncodeWithPath(String path) throws UnsupportedEncodingException {
      String result = null;
      if (path != null) {
         if (path.endsWith("/")) {
            result = URLEncoder.encode(String.format("%squery/?q=%s", path, this.build()), "UTF-8");
         } else {
            result = URLEncoder.encode(String.format("%s/query/?q=%s", path, this.build()), "UTF-8");
         }
      }

      return result;
   }

   public String buildWithPath(String path) {
      String result = null;
      if (path != null) {
         if (path.endsWith("/")) {
            result = String.format("%squery/?q=%s", path, this.build());
         } else {
            result = String.format("%s/query/?q=%s", path, this.build());
         }
      }

      return result;
   }

   public String build() {
      StringBuilder query = new StringBuilder();
      String fieldList = (String)this.properties.get("fields");
      if (fieldList != null && fieldList.length() != 0) {
         query.append("select ");
         query.append(fieldList);
         String from = (String)this.properties.get("from");
         if (from != null && from.length() != 0) {
            query.append(" from ");
            query.append(from);
            String where = (String)this.properties.get("where");
            if (where != null && where.length() > 0) {
               query.append(" where ");
               query.append(where);
            }

            String groupBy = (String)this.properties.get("groupBy");
            if (groupBy != null && groupBy.length() > 0) {
               query.append(" group by ");
               query.append(groupBy);
            }

            String having = (String)this.properties.get("having");
            if (having != null && having.length() > 0) {
               query.append(" having ");
               query.append(having);
            }

            String orderBy = (String)this.properties.get("orderBy");
            if (orderBy != null && orderBy.length() > 0) {
               query.append(" order by ");
               query.append(orderBy);
            }

            Integer limit = (Integer)this.properties.get("limit");
            if (limit != null && limit > 0) {
               query.append(" limit ");
               query.append(String.format(Locale.US, "%d", limit));
            }

            Integer offset = (Integer)this.properties.get("offset");
            if (offset != null && offset > 0) {
               query.append(" offset ");
               query.append(String.format(Locale.US, "%d", offset));
            }

            return query.toString();
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private SOQLBuilder fields(String fields) {
      this.properties.put("fields", fields);
      return this;
   }
}

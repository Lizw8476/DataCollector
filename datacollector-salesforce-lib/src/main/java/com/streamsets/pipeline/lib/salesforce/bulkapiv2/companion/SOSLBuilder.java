package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class SOSLBuilder {
   private static final String DEFAULT_ENCODING = "UTF-8";
   private final HashMap properties = new HashMap();
   private final List returning = new ArrayList();

   public static SOSLBuilder getInstanceWithSearchTerm(String searchTerm) {
      SOSLBuilder instance = new SOSLBuilder();
      instance.searchTerm(searchTerm);
      instance.limit(0);
      return instance;
   }

   private SOSLBuilder() {
   }

   public SOSLBuilder searchGroup(String searchGroup) {
      this.properties.put("searchGroup", searchGroup);
      return this;
   }

   public SOSLBuilder returning(SOSLReturningBuilder returningSpec) {
      this.returning.add(returningSpec);
      return this;
   }

   public SOSLBuilder divisionFilter(String divisionFilter) {
      this.properties.put("divisionFilter", divisionFilter);
      return this;
   }

   public SOSLBuilder dataCategory(String dataCategory) {
      this.properties.put("dataCategory", dataCategory);
      return this;
   }

   public SOSLBuilder limit(Integer limit) {
      this.properties.put("limit", limit);
      return this;
   }

   public String buildAndEncode() throws UnsupportedEncodingException {
      return URLEncoder.encode(this.build(), "UTF-8");
   }

   public String buildAndEncodeWithPath(String path) throws UnsupportedEncodingException {
      String result = null;
      if (path != null) {
         if (path.endsWith("/")) {
            result = URLEncoder.encode(String.format("%ssearch/?q=%s", path, this.build()), "UTF-8");
         } else {
            result = URLEncoder.encode(String.format("%s/search/?q=%s", path, this.build()), "UTF-8");
         }
      }

      return result;
   }

   public String buildWithPath(String path) {
      String result = null;
      if (path != null) {
         if (path.endsWith("/")) {
            result = String.format("%ssearch/?q=%s", path, this.build());
         } else {
            result = String.format("%s/search/?q=%s", path, this.build());
         }
      }

      return result;
   }

   public String build() {
      StringBuilder query = new StringBuilder();
      String searchTerm = (String)this.properties.get("searchTerm");
      if (searchTerm != null && searchTerm.length() != 0) {
         query.append(String.format("find {%s}", searchTerm));
         String searchGroup = (String)this.properties.get("searchGroup");
         if (searchGroup != null && searchGroup.length() > 0) {
            query.append(" in ");
            query.append(searchGroup);
         }

         if (this.returning != null && this.returning.size() > 0) {
            query.append(" returning ");
            query.append(((SOSLReturningBuilder)this.returning.get(0)).build());

            for(int i = 1; i < this.returning.size(); ++i) {
               query.append(", ");
               query.append(((SOSLReturningBuilder)this.returning.get(i)).build());
            }
         }

         String divisionFilter = (String)this.properties.get("divisionFilter");
         if (divisionFilter != null && divisionFilter.length() > 0) {
            query.append(" with ");
            query.append(divisionFilter);
         }

         String dataCategory = (String)this.properties.get("dataCategory");
         if (dataCategory != null && dataCategory.length() > 0) {
            query.append(" with data category ");
            query.append(dataCategory);
         }

         Integer limit = (Integer)this.properties.get("limit");
         if (limit != null && limit > 0) {
            query.append(" limit ");
            query.append(String.format("%d", limit));
         }

         return query.toString();
      } else {
         return null;
      }
   }

   private SOSLBuilder searchTerm(String searchTerm) {
      String searchValue = searchTerm == null ? "" : searchTerm;
      if (!searchValue.equals("")) {
         searchValue = searchValue.replace("\\", "\\\\");
         searchValue = searchValue.replace("+", "\\+");
         searchValue = searchValue.replace("^", "\\^");
         searchValue = searchValue.replace("~", "\\~");
         searchValue = searchValue.replace("'", "\\'");
         searchValue = searchValue.replace("-", "\\-");
         searchValue = searchValue.replace("[", "\\[");
         searchValue = searchValue.replace("]", "\\]");
         searchValue = searchValue.replace("{", "\\{");
         searchValue = searchValue.replace("}", "\\}");
         searchValue = searchValue.replace("(", "\\(");
         searchValue = searchValue.replace(")", "\\)");
         searchValue = searchValue.replace("&", "\\&");
         searchValue = searchValue.replace(":", "\\:");
         searchValue = searchValue.replace("!", "\\!");
      }

      this.properties.put("searchTerm", searchValue);
      return this;
   }
}

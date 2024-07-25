package com.streamsets.datacollector.restapi.rbean.rest;

import com.google.common.base.Splitter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;
import org.glassfish.hk2.utilities.binding.AbstractBinder;
import org.glassfish.jersey.process.internal.RequestScoped;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PaginationInfoInjectorBinder extends AbstractBinder {
   public static final String ORDER_BY_PARAM = "orderBy";
   public static final String FILTER_BY_PARAM_PREFIX = "filterBy:";
   public static final String OFFSET_PARAM = "offset";
   public static final String LEN_PARAM = "len";
   private static final Logger LOG = LoggerFactory.getLogger(PaginationInfoInjectorBinder.class);

   protected void configure() {
      this.bindFactory(PaginationInfoInjector.class).to(PaginationInfo.class).in(RequestScoped.class);
   }

   public static class PaginationInfoInjector implements Factory<PaginationInfo> {
      private final HttpServletRequest request;

      @Inject
      public PaginationInfoInjector(HttpServletRequest request) {
         this.request = request;
      }

      private long getNumber(String value, long defaultValue, String param, HttpServletRequest request) {
         if (value != null) {
            try {
               return Long.parseLong(value.trim());
            } catch (NumberFormatException var7) {
               PaginationInfoInjectorBinder.LOG.warn("Could not parse '{}' from '{}', error: ", new Object[]{param, request.getRequestURL() + "?" + request.getQueryString(), var7});
               return defaultValue;
            }
         } else {
            return defaultValue;
         }
      }

      public PaginationInfo provide() {
         String orderByData = "";
         long offset = 0L;
         long len = -1L;
         Map filterByData = new HashMap();
         if (this.request != null) {
            Map parameterMap = this.request.getParameterMap();
            String[] values = (String[])parameterMap.get("orderBy");
            orderByData = values == null ? "" : values[0];
            Iterator var9 = parameterMap.entrySet().iterator();

            while(var9.hasNext()) {
               Map.Entry entry = (Map.Entry)var9.next();
               String paramName = (String)entry.getKey();
               if (paramName.startsWith("filterBy:")) {
                  String name = paramName.substring("filterBy:".length());
                  filterByData.put(name, (String[])entry.getValue());
               }
            }

            values = (String[])parameterMap.get("offset");
            String value = values == null ? null : values[0];
            offset = this.getNumber(value, 0L, "offset", this.request);
            values = (String[])parameterMap.get("len");
            value = values == null ? null : values[0];
            len = this.getNumber(value, -1L, "len", this.request);
         }

         PaginationInfo paginationInfo = new PaginationInfo();
         paginationInfo.setOrderBy(Splitter.on(",").trimResults().omitEmptyStrings().splitToList(orderByData));
         paginationInfo.setFilterBy(filterByData);
         paginationInfo.setOffset(offset);
         paginationInfo.setLen(len);
         paginationInfo.setTotal(-1L);
         return paginationInfo;
      }

      public void dispose(PaginationInfo paginationInfo) {
      }
   }
}

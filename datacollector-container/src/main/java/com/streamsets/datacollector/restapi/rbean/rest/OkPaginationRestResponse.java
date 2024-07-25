package com.streamsets.datacollector.restapi.rbean.rest;

import com.google.common.base.Preconditions;

import java.util.List;

public class OkPaginationRestResponse<R> extends AbstractRestResponse<List<R>, OkPaginationRestResponse<R>> {
   public static final String TYPE = "PAGINATED_DATA";
   private final String breadcrumbValue;
   private PaginationInfo paginationInfo;

   private OkPaginationRestResponse() {
      super("PAGINATED_DATA");
      this.breadcrumbValue = null;
   }

   public OkPaginationRestResponse(PaginationInfo paginationInfo) {
      this(paginationInfo, null);
   }

   public OkPaginationRestResponse(PaginationInfo paginationInfo, String breadcrumbValue) {
      super("PAGINATED_DATA");
      this.setPaginationInfo(paginationInfo);
      this.breadcrumbValue = breadcrumbValue;
   }

   public OkPaginationRestResponse<R> setPaginationInfo(PaginationInfo paginationInfo) {
      Preconditions.checkNotNull(paginationInfo, "paginationInfo cannot be NULL");
      this.paginationInfo = paginationInfo;
      return this;
   }

   public PaginationInfo getPaginationInfo() {
      return this.paginationInfo;
   }

   public String getBreadcrumbValue() {
      return this.breadcrumbValue;
   }
}

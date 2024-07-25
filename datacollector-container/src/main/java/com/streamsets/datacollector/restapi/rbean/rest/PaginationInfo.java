package com.streamsets.datacollector.restapi.rbean.rest;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaginationInfo {
   private List<String> orderBy = Collections.emptyList();
   private Map<String, String[]> filterBy = Collections.emptyMap();
   private long total = -1L;
   private long offset;
   private long len = -1L;

   public List<String> getOrderBy() {
      return ImmutableList.copyOf(this.orderBy);
   }

   public PaginationInfo setOrderBy(List<String> orderBy) {
      Preconditions.checkNotNull(orderBy, "orderBy cannot be NULL");
      this.orderBy = new ArrayList(orderBy);
      return this;
   }

   public Map<String, String[]> getFilterBy() {
      return filterBy;
   }

   public PaginationInfo setFilterBy(Map<String, String[]> filterBy) {
      Preconditions.checkNotNull(filterBy, "filterBy cannot be NULL");
      this.filterBy = new HashMap(filterBy);
      return this;
   }

   public long getTotal() {
      return this.total;
   }

   public PaginationInfo setTotal(long total) {
      this.total = total;
      return this;
   }

   public long getOffset() {
      return this.offset;
   }

   public PaginationInfo setOffset(long offset) {
      this.offset = offset;
      return this;
   }

   public long getLen() {
      return this.len;
   }

   public PaginationInfo setLen(long len) {
      this.len = len;
      return this;
   }

   public String toString() {
      return "PaginationInfo{orderBy=" + this.orderBy + ", filterBy=" + this.filterBy + ", total=" + this.total + ", offset=" + this.offset + ", len=" + this.len + '}';
   }
}

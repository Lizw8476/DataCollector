package com.streamsets.pipeline.stage.origin.mysql.filters;

import com.streamsets.pipeline.stage.origin.mysql.EnrichedEvent;

public class Filters {
   public static final Filter PASS = new Filter() {
      public Filter.Result apply(EnrichedEvent event) {
         return Filter.Result.PASS;
      }

      public Filter and(Filter filter) {
         return Filters.and(this, filter);
      }

      public Filter or(Filter filter) {
         return Filters.or(this, filter);
      }

      public String toString() {
         return "Filters.PASS";
      }
   };
   public static final Filter DISCARD = new Filter() {
      public Filter.Result apply(EnrichedEvent event) {
         return Filter.Result.DISCARD;
      }

      public Filter and(Filter filter) {
         return Filters.and(this, filter);
      }

      public Filter or(Filter filter) {
         return Filters.or(this, filter);
      }

      public String toString() {
         return "Filters.DISCARD";
      }
   };

   private Filters() {
   }

   public static Filter and(Filter filter1, Filter filter2) {
      return new AndFilter(filter1, filter2);
   }

   public static Filter or(Filter filter1, Filter filter2) {
      return new OrFilter(filter1, filter2);
   }

   private static class AndFilter implements Filter {
      private final Filter filter1;
      private final Filter filter2;

      private AndFilter(Filter filter1, Filter filter2) {
         this.filter1 = filter1;
         this.filter2 = filter2;
      }

      public Filter.Result apply(EnrichedEvent event) {
         return this.filter1.apply(event) == Filter.Result.PASS ? this.filter2.apply(event) : Filter.Result.DISCARD;
      }

      public Filter and(Filter filter) {
         return new AndFilter(this, filter);
      }

      public Filter or(Filter filter) {
         return new OrFilter(this, filter);
      }

      public String toString() {
         return "AndFilter{filter1=" + this.filter1 + ", filter2=" + this.filter2 + '}';
      }

      // $FF: synthetic method
      AndFilter(Filter x0, Filter x1, Object x2) {
         this(x0, x1);
      }
   }

   private static class OrFilter implements Filter {
      private final Filter filter1;
      private final Filter filter2;

      private OrFilter(Filter filter1, Filter filter2) {
         this.filter1 = filter1;
         this.filter2 = filter2;
      }

      public Filter.Result apply(EnrichedEvent event) {
         return this.filter1.apply(event) == Filter.Result.PASS ? Filter.Result.PASS : this.filter2.apply(event);
      }

      public Filter and(Filter filter) {
         return new AndFilter(this, filter);
      }

      public Filter or(Filter filter) {
         return new OrFilter(this, filter);
      }

      public String toString() {
         return "OrFilter{filter1=" + this.filter1 + ", filter2=" + this.filter2 + '}';
      }

      // $FF: synthetic method
      OrFilter(Filter x0, Filter x1, Object x2) {
         this(x0, x1);
      }
   }
}

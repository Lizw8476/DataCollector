package com.streamsets.datacollector.runner.explorer;

import com.streamsets.systemexplorer.api.ExplorerSearcher;
import java.util.Collections;
import java.util.Map;

public class SearchRequestImpl implements ExplorerSearcher.SearchRequest {
   private final String schemaElement;
   private Map fixedSchemaElements = Collections.emptyMap();
   private String search;
   private int extraDepth;
   private boolean upTruncate;
   private int offset;
   private int len;
   private boolean boundSearch;

   public SearchRequestImpl(String schemaElement) {
      this.schemaElement = schemaElement;
   }

   public String getSchemaElement() {
      return this.schemaElement;
   }

   public Map getFixedSchemaElements() {
      return this.fixedSchemaElements;
   }

   public SearchRequestImpl setFixedSchemaElements(Map fixedSchemaElements) {
      this.fixedSchemaElements = fixedSchemaElements;
      return this;
   }

   public String getSearch() {
      return this.search;
   }

   public SearchRequestImpl setSearch(String search) {
      this.search = search;
      return this;
   }

   public int getExtraDepth() {
      return this.extraDepth;
   }

   public SearchRequestImpl setExtraDepth(int extraDepth) {
      this.extraDepth = extraDepth;
      return this;
   }

   public boolean isUpTruncate() {
      return this.upTruncate;
   }

   public SearchRequestImpl setUpTruncate(boolean upTruncate) {
      this.upTruncate = upTruncate;
      return this;
   }

   public int getOffset() {
      return this.offset;
   }

   public SearchRequestImpl setOffset(int offset) {
      this.offset = offset;
      return this;
   }

   public int getLen() {
      return this.len;
   }

   public boolean isBoundSearch() {
      return this.boundSearch;
   }

   public SearchRequestImpl setBoundSearch(boolean boundSearch) {
      this.boundSearch = boundSearch;
      return this;
   }

   public SearchRequestImpl setLen(int len) {
      this.len = len;
      return this;
   }
}

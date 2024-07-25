package com.streamsets.pipeline.stage.destination.mapr.loader;

public class MapRJsonDocumentLoaderException extends Exception {
   public MapRJsonDocumentLoaderException(String message) {
      super(message);
   }

   public MapRJsonDocumentLoaderException(String message, Exception ex) {
      super(message, ex);
   }
}

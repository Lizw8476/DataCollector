package com.streamsets.pipeline.stage.destination.client.blob;

import java.io.OutputStream;

public class Blob {
   private final OutputStream outputStream;
   private final String name;
   private final String containerName;

   public OutputStream getOutputStream() {
      return this.outputStream;
   }

   public String getName() {
      return this.name;
   }

   public String getContainerName() {
      return this.containerName;
   }

   public Blob(OutputStream outputStream, String name, String containerName) {
      this.outputStream = outputStream;
      this.name = name;
      this.containerName = containerName;
   }
}

package com.streamsets.pipeline.lib.remote;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Objects;
import org.jetbrains.annotations.NotNull;

public class SFTPStreamFactory {
   private static final int MAX_UNCONFIRMED_READ_WRITES = 64;

   public static InputStream createReadAheadInputStream(net.schmizz.sshj.sftp.RemoteFile remoteFile) {
      return createReadAheadInputStream(remoteFile, -1);
   }

   public static InputStream createReadAheadInputStream(final net.schmizz.sshj.sftp.RemoteFile remoteFile, int bufferSizeWholeFile) {
      Objects.requireNonNull(remoteFile);
      return remoteFile.new ReadAheadRemoteFileInputStream(64) {
         private static final int DEFAULT_SIZE_READ_AHEAD = 81920;
         private int size = bufferSizeWholeFile;
         private byte[] data;
         private int currentPos;
         private int last;
         private boolean eof;
         private boolean isClosed = false;


         public synchronized void close() throws IOException {
            if (!this.isClosed) {
               remoteFile.close();
               this.isClosed = true;
            }

         }

         public int read(@NotNull byte[] b) throws IOException {
            return super.read(b, 0, b.length);
         }

         public int read(byte[] into, int off, int len) throws IOException {
            if (this.eof) {
               return -1;
            } else {
               if (this.data == null) {
                  this.init();
               }

               int counter = 0;

               for(int i = 0; i < len; ++i) {
                  if (this.currentPos == 0) {
                     this.fillBuffer();
                     if (this.eof) {
                        break;
                     }
                  }

                  into[i + off] = this.data[this.currentPos];
                  this.currentPos = (this.currentPos + 1) % this.last;
                  ++counter;
               }

               return counter == 0 ? -1 : counter;
            }
         }

         public void fillBuffer() throws IOException {
            int last = super.read(this.data, 0, this.size);
            if (last == -1) {
               this.eof = true;
            } else {
               this.last = last;
            }

         }

         private void init() {
            if (this.size <= 0) {
               this.size = DEFAULT_SIZE_READ_AHEAD;
            }

            this.data = new byte[this.size];
            this.currentPos = 0;
            this.eof = false;
         }
      };
   }

   public static InputStream createInputStream(final net.schmizz.sshj.sftp.RemoteFile remoteFile) {
      Objects.requireNonNull(remoteFile);
      return remoteFile.new RemoteFileInputStream() {
         private boolean isClosed = false;

         public synchronized void close() throws IOException {
            if (!this.isClosed) {
               remoteFile.close();
               this.isClosed = true;
            }

         }
      };
   }

   public static OutputStream createOutputStream(final net.schmizz.sshj.sftp.RemoteFile remoteFile) {
      Objects.requireNonNull(remoteFile);
      return remoteFile.new RemoteFileOutputStream(0L, 64) {
         private boolean isClosed = false;

         public synchronized void close() throws IOException {
            if (!this.isClosed) {
               remoteFile.close();
               this.isClosed = true;
            }

         }
      };
   }
}

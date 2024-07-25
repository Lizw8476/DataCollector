package com.streamsets.pipeline.lib.sdcipc;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.http.HttpRequestFragmenter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.io.output.ByteArrayOutputStream;

public class SdcIpcRequestFragmenter implements HttpRequestFragmenter {
   static final byte BASE_MAGIC_NUMBER = -96;
   static final byte JSON1_MAGIC_NUMBER = -95;
   static final String APPLICATION_BINARY = "application/binary";
   static final String X_SDC_JSON1_FRAGMENTABLE_HEADER = "X-SDC-JSON1-FRAGMENTABLE";

   public List init(Stage.Context context) {
      return new ArrayList();
   }

   public void destroy() {
   }

   static boolean copy(InputStream input, OutputStream output, int limit) throws IOException {
      byte[] buffer = new byte[8024];
      boolean eof = false;

      while(limit > 0 && !eof) {
         int readLimit = Math.min(buffer.length, limit);
         int read = input.read(buffer, 0, readLimit);
         eof = read == -1;
         if (!eof) {
            output.write(buffer, 0, read);
            limit -= read;
         }
      }

      return eof;
   }

   static int findEndOfLastLineBeforeLimit(byte[] buffer, int limit) {
      for(int i = limit - 1; i > 0; --i) {
         if (buffer[i] == 10) {
            return i + 1;
         }
      }

      return -1;
   }

   static byte[] extract(InputStream is, ByteArrayOutputStream overflowBuffer, int limit) throws IOException {
      byte[] message;
      byte[] data;
      if (copy(is, overflowBuffer, limit - overflowBuffer.size())) {
         if (overflowBuffer.size() == 0) {
            message = null;
         } else {
            data = overflowBuffer.toByteArray();
            message = new byte[data.length + 1];
            message[0] = -95;
            System.arraycopy(data, 0, message, 1, data.length);
            overflowBuffer.reset();
         }
      } else {
         data = overflowBuffer.toByteArray();
         int lastEOL = findEndOfLastLineBeforeLimit(data, limit);
         if (lastEOL == -1) {
            throw new IOException(Utils.format("Maximum message size '{}' exceeded", new Object[]{limit}));
         }

         message = new byte[lastEOL + 1];
         message[0] = -95;
         System.arraycopy(data, 0, message, 1, lastEOL);
         overflowBuffer.reset();
         overflowBuffer.write(data, lastEOL, data.length - lastEOL);
      }

      return message;
   }

   public boolean validate(HttpServletRequest req, HttpServletResponse res) throws IOException {
      boolean valid;
      if (!"application/binary".equalsIgnoreCase(req.getContentType())) {
         res.sendError(415, "Unsupported content type: " + req.getContentType());
         valid = false;
      } else if (!"true".equalsIgnoreCase(req.getHeader("X-SDC-JSON1-FRAGMENTABLE"))) {
         res.sendError(415, "Missing 'X-SDC-JSON1-FRAGMENTABLE' header");
         valid = false;
      } else {
         valid = true;
      }

      return valid;
   }

   public List fragment(InputStream is, int fragmentSizeKB, int maxSizeKB) throws IOException {
      int fragmentSizeB = fragmentSizeKB * 1000;
      int maxSizeB = maxSizeKB * 1000;
      return this.fragmentInternal(is, fragmentSizeB, maxSizeB);
   }

   List fragmentInternal(InputStream is, int fragmentSizeB, int maxSizeB) throws IOException {
      List list = new ArrayList();
      int size = 0;
      int magicByte = is.read();
      if (magicByte == -1) {
         throw new IOException("Request has no data");
      } else if (((byte)magicByte & -95) != -95) {
         throw new IOException(Utils.format("Data is not JSON1, unsupported magic byte '{}'", new Object[]{magicByte}));
      } else {
         ByteArrayOutputStream baos = new ByteArrayOutputStream(fragmentSizeB);

         for(byte[] message = extract(is, baos, fragmentSizeB - 2); message != null; message = extract(is, baos, fragmentSizeB - 2)) {
            size += message.length;
            if (size > maxSizeB) {
               throw new IOException(Utils.format("Maximum data size '{}' exceeded", new Object[]{maxSizeB}));
            }

            list.add(message);
         }

         return list;
      }
   }
}

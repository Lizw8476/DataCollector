package com.streamsets.datacollector.security.usermgnt;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class RealmUsers {
   static final Pattern ESCAPED_PATTERN = Pattern.compile("\\\\([:= ])");
   private final List<Line> lines;

   private RealmUsers(List lines) {
      this.lines = lines;
   }

   public static RealmUsers parse(BufferedReader reader) throws IOException {
      Utils.checkNotNull(reader, "reader");
      List lines = new ArrayList();

      for(String str = reader.readLine(); str != null; str = reader.readLine()) {
         str = ESCAPED_PATTERN.matcher(str).replaceAll("$1");
         Object line;
         if (EmptyLine.PATTERN.matcher(str).matches()) {
            line = new EmptyLine();
         } else if (CommentLine.PATTERN.matcher(str).matches()) {
            line = new CommentLine(str);
         } else if (MD5UserLine.PATTERN.matcher(str).matches()) {
            line = new MD5UserLine(str);
         } else {
            if (!ClearUserLine.PATTERN.matcher(str).matches()) {
               throw new IOException("Invalid Realm file line: " + str);
            }

            line = new ClearUserLine(str);
         }

         lines.add(line);
      }

      return new RealmUsers(lines);
   }

   List<UserLine> list() {
      return (List)this.lines.stream().filter((l) -> {
         return l.getId() != null;
      }).collect(Collectors.toList());
   }

   public UserLine find(String user) {
      Utils.checkNotNull(user, "user");
      return (UserLine)this.lines.stream().filter((l) -> {
         return user.equals(l.getId());
      }).findFirst().orElse(null);
   }

   public boolean add(UserLine userLine) {
      Utils.checkNotNull(userLine, "userLine");
      boolean added = false;
      if (this.find(userLine.getUser()) == null) {
         this.lines.add(userLine);
         added = true;
      }

      return added;
   }

   public void delete(String user) {
      Utils.checkNotNull(user, "user");
      this.lines.removeIf((line) -> {
         return user.equals(line.getId());
      });
   }

   public void write(Writer writer) throws IOException {
      Iterator var2 = this.lines.iterator();

      while(var2.hasNext()) {
         Line line = (Line)var2.next();
         writer.write(line.getValue() + "\n");
      }

      writer.flush();
   }
}

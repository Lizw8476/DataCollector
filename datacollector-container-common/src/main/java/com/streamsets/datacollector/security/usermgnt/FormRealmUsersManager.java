package com.streamsets.datacollector.security.usermgnt;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.BufferedReader;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.List;
import java.util.stream.Collectors;

public class FormRealmUsersManager implements UsersManager, Closeable {
   private final UserLineCreator userLineCreator;
   private final long resetValidityMillis;
   private final DataStore dataStore;
   private final RealmUsers realmUsers;
   private boolean dirty;

   public FormRealmUsersManager(UserLineCreator userLineCreator, File file, long resetValidityMillis) throws IOException {
      this.userLineCreator = (UserLineCreator)Utils.checkNotNull(userLineCreator, "userLineCreator");
      this.resetValidityMillis = resetValidityMillis;
      this.dataStore = new DataStore((File)Utils.checkNotNull(file, "file"));
      BufferedReader reader = new BufferedReader(new InputStreamReader(this.dataStore.getInputStream()));

      try {
         this.realmUsers = RealmUsers.parse(reader);
      } catch (Throwable var9) {
         try {
            reader.close();
         } catch (Throwable var8) {
            var9.addSuppressed(var8);
         }

         throw var9;
      }

      reader.close();
   }

   public void close() throws IOException {
      if (this.dirty) {
         try {
            OutputStream os = this.dataStore.getOutputStream();

            try {
               Writer writer = new OutputStreamWriter(os);

               try {
                  this.realmUsers.write(writer);
                  this.dataStore.commit(os);
               } catch (Throwable var13) {
                  try {
                     writer.close();
                  } catch (Throwable var12) {
                     var13.addSuppressed(var12);
                  }

                  throw var13;
               }

               writer.close();
            } catch (Throwable var14) {
               if (os != null) {
                  try {
                     os.close();
                  } catch (Throwable var11) {
                     var14.addSuppressed(var11);
                  }
               }

               throw var14;
            }

            if (os != null) {
               os.close();
            }
         } finally {
            this.dataStore.release();
         }
      }

   }

   public String create(String user, String email, List groups, List roles) {
      UserLine userLine = this.userLineCreator.create(user, email, groups, roles, "dummy");
      String resetPassword = userLine.resetPassword(this.resetValidityMillis);
      if (this.realmUsers.add(userLine)) {
         this.dirty = true;
      } else {
         resetPassword = null;
      }

      return resetPassword;
   }

   public User get(String user) {
      User u = null;
      UserLine userLine = this.realmUsers.find(user);
      if (userLine != null) {
         u = new User(userLine);
      }

      return u;
   }

   public String resetPassword(String user) {
      UserLine userLine = this.realmUsers.find(user);
      Preconditions.checkNotNull(userLine, "User does not exist");
      String resetPassword = userLine.resetPassword(this.resetValidityMillis);
      this.dirty = true;
      return resetPassword;
   }

   public void setPasswordFromReset(String user, String resetPassword, String password) {
      UserLine userLine = this.realmUsers.find(user);
      Preconditions.checkNotNull(userLine, "User does not exist");
      userLine.setPasswordFromReset(resetPassword, password);
      this.dirty = true;
   }

   public void changePassword(String user, String oldPassword, String newPassword) {
      UserLine userLine = this.realmUsers.find(user);
      Preconditions.checkNotNull(userLine, "User does not exist");
      userLine.setPassword(oldPassword, newPassword);
      this.dirty = true;
   }

   public boolean verifyPassword(String user, String password) {
      UserLine userLine = this.realmUsers.find(user);
      Preconditions.checkNotNull(userLine, "User does not exist");
      return userLine.verifyPassword(password);
   }

   public void delete(String user) {
      UserLine userLine = this.realmUsers.find(user);
      Preconditions.checkNotNull(userLine, "User does not exist");
      this.realmUsers.delete(user);
      this.dirty = true;
   }

   public void update(String user, String email, List groups, List roles) {
      UserLine userLine = this.realmUsers.find(user);
      Preconditions.checkNotNull(userLine, "User does not exist");
      userLine.setEmail(email);
      userLine.setGroups(groups);
      userLine.setRoles(roles);
      this.dirty = true;
   }

   public List<User> listUsers() {
      return (List)this.realmUsers.list().stream().map(User::new).collect(Collectors.toList());
   }

   public List<String> listGroups() {
      return listUsers().stream()
              .flatMap(u -> u.getGroups().stream())
              .distinct()
              .sorted(String::compareTo)
              .collect(Collectors.toList());
   }
}

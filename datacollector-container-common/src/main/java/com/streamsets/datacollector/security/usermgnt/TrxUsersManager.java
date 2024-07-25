package com.streamsets.datacollector.security.usermgnt;

import com.google.common.annotations.VisibleForTesting;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

public class TrxUsersManager implements UsersManager {
   private final Lock writeLock;
   private final Lock readLock;
   private final File usersFile;
   private final long expirationMillis;
   private volatile List users;
   private volatile Map userMap;
   private volatile List groups;

   public TrxUsersManager(File usersFile) throws IOException {
      this(usersFile, TimeUnit.HOURS.toMillis(2L));
   }

   @VisibleForTesting
   public TrxUsersManager(File usersFile, long expirationMillis) throws IOException {
      ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
      this.writeLock = rwLock.writeLock();
      this.readLock = rwLock.readLock();
      this.usersFile = usersFile;
      this.expirationMillis = expirationMillis;
      this.reload();
   }

   Object execute(Command command) throws IOException {
      FormRealmUsersManager usersManager = new FormRealmUsersManager(UserLineCreator.getMD5Creator(), this.usersFile, this.expirationMillis);

      Object var3;
      try {
         var3 = command.execute(usersManager);
      } catch (Throwable var6) {
         try {
            usersManager.close();
         } catch (Throwable var5) {
            var6.addSuppressed(var5);
         }

         throw var6;
      }

      usersManager.close();
      return var3;
   }

   void reload() throws IOException {
      this.writeLock.lock();

      try {
         this.execute((mgr) -> {
            this.users = mgr.listUsers();
            this.groups = mgr.listGroups();
            return null;
         });
         this.userMap = (Map)this.users.stream().collect(Collectors.toMap(User::getUser, (u) -> {
            return u;
         }));
      } finally {
         this.writeLock.unlock();
      }

   }

   public String create(String user, String email, List groups, List roles) throws IOException {
      String resetPassword = (String)this.execute((mgr) -> {
         return mgr.create(user, email, groups, roles);
      });
      this.reload();
      return resetPassword;
   }

   public User get(String user) {
      this.readLock.lock();

      User var2;
      try {
         var2 = (User)this.userMap.get(user);
      } finally {
         this.readLock.unlock();
      }

      return var2;
   }

   public String resetPassword(String user) throws IOException {
      this.readLock.lock();

      String var2;
      try {
         var2 = (String)this.execute((mgr) -> {
            return mgr.resetPassword(user);
         });
      } finally {
         this.readLock.unlock();
      }

      return var2;
   }

   public void setPasswordFromReset(String user, String resetPassword, String password) throws IOException {
      this.readLock.lock();

      try {
         this.execute((mgr) -> {
            mgr.setPasswordFromReset(user, resetPassword, password);
            return null;
         });
      } finally {
         this.readLock.unlock();
      }

   }

   public void changePassword(String user, String oldPassword, String newPassword) throws IOException {
      this.readLock.lock();

      try {
         this.execute((mgr) -> {
            mgr.changePassword(user, oldPassword, newPassword);
            return null;
         });
      } finally {
         this.readLock.unlock();
      }

   }

   public boolean verifyPassword(String user, String password) throws IOException {
      this.readLock.lock();

      boolean var3;
      try {
         var3 = (Boolean)this.execute((mgr) -> {
            return mgr.verifyPassword(user, password);
         });
      } finally {
         this.readLock.unlock();
      }

      return var3;
   }

   public void delete(String user) throws IOException {
      this.writeLock.lock();

      try {
         this.execute((mgr) -> {
            mgr.delete(user);
            return null;
         });
         this.reload();
      } finally {
         this.writeLock.unlock();
      }

   }

   public void update(String user, String email, List groups, List roles) throws IOException {
      this.writeLock.lock();

      try {
         this.execute((mgr) -> {
            mgr.update(user, email, groups, roles);
            return null;
         });
         this.reload();
      } finally {
         this.writeLock.unlock();
      }

   }

   public List listUsers() {
      this.readLock.lock();

      List var1;
      try {
         var1 = this.users;
      } finally {
         this.readLock.unlock();
      }

      return var1;
   }

   public List listGroups() {
      this.readLock.lock();

      List var1;
      try {
         var1 = this.groups;
      } finally {
         this.readLock.unlock();
      }

      return var1;
   }

   interface Command {
      Object execute(UsersManager var1) throws IOException;
   }
}

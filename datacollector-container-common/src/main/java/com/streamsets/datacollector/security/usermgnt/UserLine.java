package com.streamsets.datacollector.security.usermgnt;

import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public abstract class UserLine extends Line {
   private final String mode;
   private final Hasher hasher;
   private String user;
   private String email;
   private List groups;
   private String hash;
   private List roles;

   protected static String getUserLineRegex(String mode) {
      Utils.checkNotNull(mode, "mode");
      mode = mode.isEmpty() ? "" : mode + ":";
      return "^\\s*([\\w@.]*):\\s*" + mode + "([\\w\\-:]*),user(\\s*$|,.*$)";
   }

   protected UserLine(String mode, Hasher hasher, String value) {
      super(Line.Type.USER, null);
      this.mode = (String)Utils.checkNotNull(mode, "mode");
      this.hasher = (Hasher)Utils.checkNotNull(hasher, "hasher");
      this.parse((String)Utils.checkNotNull(value, "value"));
   }

   protected UserLine(String mode, Hasher hasher, String user, String email, List groups, List roles, String password) {
      super(Line.Type.USER, null);
      this.mode = (String)Utils.checkNotNull(mode, "mode");
      this.hasher = (Hasher)Utils.checkNotNull(hasher, "hasher");
      this.user = (String)Utils.checkNotNull(user, "user");
      this.email = email;
      this.groups = (List)Utils.checkNotNull(groups, "groups");
      this.roles = (List)Utils.checkNotNull(roles, "roles");
      this.hash = hasher.hash(user, (String)Utils.checkNotNull(password, "password"));
   }

   public String getMode() {
      return this.mode;
   }

   protected Hasher getHasher() {
      return this.hasher;
   }

   protected abstract Pattern getPattern();

   private void parse(String value) {
      Matcher matcher = this.getPattern().matcher(value);
      if (matcher.matches()) {
         this.user = matcher.group(1);
         this.hash = matcher.group(2);
         List<String> list = Splitter.on(",").omitEmptyStrings().trimResults().splitToList(matcher.group(3));
         this.email = (String)list.stream().filter((e) -> {
            return e.startsWith("email:");
         }).findFirst().map((s) -> {
            return s.substring("email:".length());
         }).orElse("");
         this.groups = (List)list.stream().filter((e) -> {
            return e.startsWith("group:");
         }).map((g) -> {
            return g.substring("group:".length());
         }).collect(Collectors.toList());
         this.groups = ImmutableList.builder().add("all").addAll(this.groups).build();
         this.roles = (List)list.stream().filter((e) -> {
            return !(e.startsWith("email:") | e.startsWith("group:"));
         }).collect(Collectors.toList());
      }

   }

   public String getUser() {
      return this.user;
   }

   public String getHash() {
      return this.hash;
   }

   public UserLine setPassword(String oldPassword, String newPassword) {
      Utils.checkNotNull(oldPassword, "oldPassword");
      Utils.checkNotNull(newPassword, "newPassword");
      if (this.verifyPassword(oldPassword)) {
         this.hash = this.hasher.hash(this.getUser(), newPassword);
         return this;
      } else {
         throw new IllegalArgumentException("Invalid old password");
      }
   }

   public boolean verifyPassword(String password) {
      Utils.checkNotNull(password, "password");
      String computedHash = this.hasher.hash(this.getUser(), password);
      return computedHash.equalsIgnoreCase(this.hash);
   }

   public String resetPassword(long validForMillis) {
      String resetValue = UUID.randomUUID().toString() + ":" + (System.currentTimeMillis() + validForMillis);
      this.hash = this.hasher.hash(this.getUser(), this.hasher.hash(this.getUser(), resetValue));
      return resetValue;
   }

   public void setPasswordFromReset(String resetValue, String newPassword) {
      int expirationIdx = resetValue.lastIndexOf(":");
      if (expirationIdx == -1) {
         throw new IllegalArgumentException("Invalid reset value");
      } else {
         long expiration = Long.parseLong(resetValue.substring(expirationIdx + 1));
         if (expiration < System.currentTimeMillis()) {
            throw new IllegalArgumentException("Password reset expired");
         } else {
            String computedHash = this.hasher.hash(this.getUser(), this.hasher.hash(this.getUser(), resetValue));
            if (!computedHash.equals(this.hash)) {
               throw new IllegalArgumentException("Invalid reset value");
            } else {
               this.hash = this.hasher.hash(this.getUser(), newPassword);
            }
         }
      }
   }

   public String getEmail() {
      return this.email;
   }

   public UserLine setEmail(String email) {
      this.email = email;
      return this;
   }

   public List<String> getGroups() {
      return this.groups;
   }

   public UserLine setGroups(List groups) {
      this.groups = (List)groups.stream().filter((g) -> {
         return !g.equals("all");
      }).collect(Collectors.toList());
      return this;
   }

   public List getRoles() {
      return this.roles;
   }

   public UserLine setRoles(List roles) {
      Utils.checkNotNull(roles, "roles");
      this.roles = roles;
      return this;
   }

   public String getId() {
      return this.getUser();
   }

   public String getValue() {
      List realmRoles = (List)Stream.concat(this.groups.stream().filter((g) -> {
         return !g.equals("all");
      }).map((g) -> {
         return "group:" + g;
      }), this.roles.stream()).collect(Collectors.toList());
      return String.format("%s: %s:%s,user,%s,%s", this.getUser(), this.getMode(), this.getHash(), "email:" + this.getEmail(), realmRoles.stream().collect(Collectors.joining(",")));
   }

   public interface Hasher {
      String hash(String var1, String var2);
   }
}

package com.streamsets.lib.security.http;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.codec.digest.DigestUtils;

public class DisconnectedSecurityInfo {
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   private final Map<String, Entry> entries = new HashMap();

   public List<Entry> getEntries() {
      return new ArrayList(this.entries.values());
   }

   public void setEntries(List<Entry> entries) {
      this.entries.clear();
      Iterator var2 = entries.iterator();

      while(var2.hasNext()) {
         Entry entry = (Entry)var2.next();
         this.entries.put(entry.getUserNameSha(), entry);
      }

   }

   public Entry getEntry(String userName) {
      return (Entry)this.entries.get(DigestUtils.sha256Hex(userName));
   }

   public void addEntry(String userName, String passwordHash, List<String> roles, List<String> groups) {
      Entry entry = new Entry();
      entry.setUserNameSha(DigestUtils.sha256Hex(userName));
      entry.setPasswordHash(passwordHash);
      entry.getRoles().addAll(roles);
      entry.getGroups().addAll(groups);
      this.entries.put(entry.getUserNameSha(), entry);
   }

   public String toJsonString() {
      try {
         return OBJECT_MAPPER.writeValueAsString(this);
      } catch (IOException var2) {
         throw new RuntimeException("Should never happen: " + var2.toString(), var2);
      }
   }

   public void toJsonFile(File file) throws IOException {
      OBJECT_MAPPER.writeValue(file, this);
   }

   public static DisconnectedSecurityInfo fromJsonString(String json) throws IOException {
      return (DisconnectedSecurityInfo)OBJECT_MAPPER.readValue(json, DisconnectedSecurityInfo.class);
   }

   public static DisconnectedSecurityInfo fromJsonFile(File file) throws IOException {
      return (DisconnectedSecurityInfo)OBJECT_MAPPER.readValue(file, DisconnectedSecurityInfo.class);
   }

   static {
      OBJECT_MAPPER.enable(SerializationFeature.INDENT_OUTPUT);
      OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
   }

   public static class Entry {
      private String userNameSha;
      private String passwordHash;
      private List<String> roles = new ArrayList();
      private List<String> groups = new ArrayList();

      public String getUserNameSha() {
         return this.userNameSha;
      }

      public void setUserNameSha(String userNameSha) {
         this.userNameSha = userNameSha;
      }

      public String getPasswordHash() {
         return this.passwordHash;
      }

      public void setPasswordHash(String passwordHash) {
         this.passwordHash = passwordHash;
      }

      public List<String> getRoles() {
         return this.roles;
      }

      public List<String> getGroups() {
         return this.groups;
      }
   }
}

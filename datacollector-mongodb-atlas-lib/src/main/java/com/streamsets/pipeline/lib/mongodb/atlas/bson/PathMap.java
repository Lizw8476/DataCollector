package com.streamsets.pipeline.lib.mongodb.atlas.bson;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.apache.commons.text.RandomStringGenerator;

public class PathMap {
   private static final HashMap createdIdentifiers = new HashMap();
   private final String original;
   private final String bsonNotation;
   private final String sdcNotation;
   private List pathElements;
   private String[] pathArray;
   private boolean containsArray = false;
   private String lastIdentifier;

   public PathMap(String path) {
      this.original = path;
      this.createPathArray();
      this.bsonNotation = this.getNotation(".");
      this.sdcNotation = this.getNotation("/");
   }

   public static PathMap create(String path) {
      return new PathMap(path);
   }

   public String asDotNotation() {
      return this.bsonNotation;
   }

   public String asSlashNotation() {
      return this.sdcNotation;
   }

   public String getLastIdentifier() {
      return this.lastIdentifier;
   }

   public boolean hasArray() {
      return this.containsArray;
   }

   public String getPathItem(int level) {
      return level >= 0 && !this.pastEndOfPath(level) ? this.pathArray[level] : null;
   }

   public boolean atEndOfPath(int level) {
      return level == this.pathArray.length - 1;
   }

   public boolean pastEndOfPath(int level) {
      return level >= this.pathArray.length;
   }

   public List getPathElements() {
      return this.pathElements;
   }

   public PathElement getTerminalPathElement() {
      return (PathElement)this.pathElements.get(this.pathElements.size() - 1);
   }

   public String getArrayPath() {
      if (!this.containsArray) {
         return null;
      } else {
         for(int x = this.pathElements.size() - 1; x > 0; --x) {
            PathElement pathelement = (PathElement)this.pathElements.get(x);
            if (pathelement.isArray) {
               return pathelement.expandedPath;
            }
         }

         return null;
      }
   }

   private String getNotation(String delimiter) {
      ArrayList notationElements = new ArrayList();
      String leadingDelimiter = delimiter.equals("/") ? "/" : "";
      Iterator var4;
      PathElement element;
      if (delimiter.equals(".")) {
         var4 = this.pathElements.iterator();

         while(var4.hasNext()) {
            element = (PathElement)var4.next();
            notationElements.add(element.value);
            if (!Objects.isNull(element.identifier) && !element.identifier.isEmpty()) {
               notationElements.add("$[" + element.identifier + "]");
            }
         }
      } else {
         if (!delimiter.equals("/")) {
            throw new IllegalArgumentException();
         }

         var4 = this.pathElements.iterator();

         while(var4.hasNext()) {
            element = (PathElement)var4.next();
            notationElements.add(element.value + (element.isArray ? "[0]" : ""));
         }
      }

      return notationElements.isEmpty() ? null : leadingDelimiter + String.join(delimiter, notationElements);
   }

   private void createPathArray() {
      String QUOTED_ELEMENT_SPLITTER = "(?=([^\"]*\"[^\"]*\")*[^\"]*$)";
      String[] pathParts;
      if (this.original.startsWith("/")) {
         String path = this.original.substring("/".length());
         pathParts = path.split(Pattern.quote("/") + "(?=([^\"]*\"[^\"]*\")*[^\"]*$)");
      } else {
         pathParts = this.original.split(Pattern.quote(".") + "(?=([^\"]*\"[^\"]*\")*[^\"]*$)");
      }

      ArrayList myPathElements = new ArrayList();
      this.lastIdentifier = "";
      StringBuilder path = new StringBuilder();
      StringBuilder expandedPath = new StringBuilder();

      for(int currPart = 0; currPart < pathParts.length; ++currPart) {
         if (!pathParts[currPart].startsWith("$[")) {
            String[] filterArr = pathParts[currPart].split(Pattern.quote("|"));
            String[] elWithArrNumber = filterArr[0].split(Pattern.quote("["));
            String pathItem = elWithArrNumber[0];
            String add = (path.length() == 0 ? "" : ".") + pathItem;
            path.append(add);
            expandedPath.append(add);
            PathElement newPathElement = new PathElement(pathItem);
            if (filterArr.length > 1) {
               newPathElement.filterField = filterArr[1].split("=")[0];
               newPathElement.filterValue = filterArr[1].split("=")[1];
            }

            if (!this.lastIdentifier.isEmpty()) {
               this.lastIdentifier = String.join(".", this.lastIdentifier, pathParts[currPart]);
            }

            if (currPart < pathParts.length - 1 && (pathParts[currPart + 1].startsWith("$[") || elWithArrNumber.length > 1)) {
               newPathElement.isArray = true;
               this.containsArray = true;
               String identifier;
               if (elWithArrNumber.length > 1) {
                  identifier = (String)createdIdentifiers.get(newPathElement.expandedPath);
                  if (identifier == null) {
                     identifier = (new RandomStringGenerator.Builder()).withinRange(97, 122).build().generate(6);
                     createdIdentifiers.put(newPathElement.expandedPath, identifier);
                  }
               } else {
                  identifier = pathParts[currPart + 1].replace("$[", "").replace("]", "");
               }

               expandedPath.append(".").append("$[").append(identifier).append("]");
               newPathElement.identifier = identifier;
               this.lastIdentifier = newPathElement.identifier;
            }

            newPathElement.path = path.toString();
            newPathElement.expandedPath = expandedPath.toString();
            myPathElements.add(newPathElement);
         }
      }

      this.pathArray = pathParts;
      this.pathElements = myPathElements;
   }
}

package com.streamsets.pipeline.lib.xml.xpath;

import com.google.common.base.Strings;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import javax.xml.namespace.QName;
import javax.xml.stream.events.Attribute;
import javax.xml.stream.events.StartElement;

class ElementMatcherImpl implements ElementMatcher {
   private boolean byIndex = false;
   private boolean byAttribute = false;
   private int index = 0;
   private String attributeName = null;
   private String attributeValue = null;
   private boolean wildcardElement = false;
   private final String elementName;
   private int numElementsSeen = 0;
   private final String namespacePrefix;
   private final Map namespaces = new HashMap();
   private final boolean ignoreNamespaces;

   ElementMatcherImpl(String xPathPart, Map namespaces, boolean ignoreNamespaces) {
      this.ignoreNamespaces = ignoreNamespaces;
      int nsSeparatorIndex = xPathPart.indexOf(58);
      String xPathLocalPart = xPathPart;
      if (nsSeparatorIndex > 0) {
         this.namespacePrefix = xPathPart.substring(0, nsSeparatorIndex);
         xPathLocalPart = xPathPart.substring(nsSeparatorIndex + 1);
      } else {
         this.namespacePrefix = null;
      }

      if (namespaces != null) {
         this.namespaces.putAll(namespaces);
      }

      int qualifierStart = xPathLocalPart.lastIndexOf(91);
      if (qualifierStart > 0) {
         int qualifierEnd = xPathLocalPart.lastIndexOf(93);
         if (xPathLocalPart.charAt(qualifierStart + 1) == '@') {
            this.byAttribute = true;
            int equalsIndex = xPathLocalPart.lastIndexOf(61);
            this.attributeName = xPathLocalPart.substring(qualifierStart + 2, equalsIndex);
            this.attributeValue = xPathLocalPart.substring(equalsIndex + 2, qualifierEnd - 1);
         } else {
            this.byIndex = true;
            this.index = Integer.parseInt(xPathLocalPart.substring(qualifierStart + 1, qualifierEnd));
         }

         this.elementName = xPathLocalPart.substring(0, qualifierStart);
      } else {
         this.elementName = xPathLocalPart;
      }

      if ("*".equals(this.elementName)) {
         this.wildcardElement = true;
      }

   }

   public boolean checkStartElement(StartElement startElement) {
      if (!this.wildcardElement && !this.isQualifiedMatch(startElement.getName())) {
         return false;
      } else {
         ++this.numElementsSeen;
         if (this.byIndex) {
            return this.numElementsSeen == this.index;
         } else if (!this.byAttribute) {
            return true;
         } else {
            Iterator attrIter = startElement.getAttributes();

            Attribute attrib;
            do {
               if (!attrIter.hasNext()) {
                  return false;
               }

               attrib = (Attribute)attrIter.next();
            } while((!attrib.getName().getLocalPart().equals(this.attributeName) || !"*".equals(this.attributeValue)) && !attrib.getValue().equals(this.attributeValue));

            return true;
         }
      }
   }

   private boolean isQualifiedMatch(QName elementQName) {
      boolean namespaceMatches;
      if (this.namespacePrefix == null) {
         namespaceMatches = this.ignoreNamespaces || Strings.isNullOrEmpty(elementQName.getNamespaceURI());
      } else {
         namespaceMatches = this.namespaces.containsKey(this.namespacePrefix) && ((String)this.namespaces.get(this.namespacePrefix)).equals(elementQName.getNamespaceURI());
      }

      return elementQName.getLocalPart().equals(this.elementName) && namespaceMatches;
   }
}

package com.streamsets.systemexplorer.api;

import com.streamsets.pipeline.api.impl.Utils;

import javax.swing.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ExplorerSchema {
   private static final Pattern WORD_PATTERN = Pattern.compile("\\w+");
   private final Set root;
   private final java.util.Set<String> elementNames;
   private final Map parents;

   private ExplorerSchema() {
      this.root = null;
      this.elementNames = Collections.emptySet();
      this.parents = Collections.emptyMap();
   }

   protected ExplorerSchema(Element element, Element... elements) {
      Utils.checkNotNull(element, "element");
      List<Element> elementList = new ArrayList();
      elementList.add(element);
      elementList.addAll(Arrays.asList(elements));
      this.root = new Set(true, "", "", true, false, elementList, Collections.emptyMap(), Collections.singletonList(new Attribute("name", "name")));
      List<String> names = new ArrayList();
      this.visit(this.root, (e) -> {
         names.addAll(this.getSchemaElementNames(e));
      });
      java.util.Set dupNames = (java.util.Set)names.stream().filter((name) -> {
         return Collections.frequency(names, name) > 1;
      }).collect(Collectors.toSet());
      if (!dupNames.isEmpty()) {
         throw new IllegalArgumentException(String.format("ExplorerSchema '%s' has duplicate elements: '%s'", this.getClass().getSimpleName(), dupNames));
      } else {
         this.elementNames = Collections.unmodifiableSet(new HashSet(names));
         this.parents = (Map)this.elementNames.stream().collect(Collectors.toMap((name) -> {
            return name;
         }, (name) -> {
            List list = new ArrayList();
            findParents(this.getRoot().getElements(), name, list);
            return Collections.unmodifiableList(list);
         }));
      }
   }

   private void visit(Element element, Consumer<Element> visitor) {
      visitor.accept(element);
      element.asSet().ifPresent((set) -> {
         set.getElements().forEach((e) -> {
            this.visit(e, visitor);
         });
      });
   }

   private List getSchemaElementNames(Element element) {
      return element.getName().isEmpty() ? Collections.emptyList() : (List)Stream.concat(Stream.of(element.getName()), element.getAdditionalNamesIcons().keySet().stream()).collect(Collectors.toList());
   }

   private static boolean findParents(List schemaElements, String name, List parents) {
      boolean found = false;
      Iterator var4 = schemaElements.iterator();

      Element schemaElement;
      do {
         if (!var4.hasNext()) {
            return found;
         }

         schemaElement = (Element)var4.next();
         found |= schemaElement.getName().equals(name);
      } while(found || !(schemaElement instanceof Set) || !findParents(((Set)schemaElement).getElements(), name, parents));

      parents.add(0, schemaElement.getName());
      return true;
   }

   public Set getRoot() {
      return this.root;
   }

   public java.util.Set getElementNames() {
      return this.elementNames;
   }

   public List getParents(String elementName) {
      return (List)this.parents.get(Utils.checkNotNull(elementName, "elementName"));
   }

   private Element findElement(Element element, String name) {
      if (element.getName().equals(name)) {
         return element;
      } else {
         if (element.asSet().isPresent()) {
            Iterator var3 = ((Set)element.asSet().get()).getElements().iterator();

            while(var3.hasNext()) {
               Element child = (Element)var3.next();
               element = this.findElement(child, name);
               if (element != null) {
                  return element;
               }
            }
         }

         return null;
      }
   }

   private java.util.Set getChildrenName(Element element, int upToChildDepth) {
      if (upToChildDepth != 0 && !element.asAtom().isPresent()) {
         java.util.Set names = new HashSet();
         ((Set)element.asSet().get()).getElements().forEach((e) -> {
            names.add(e.getName());
            names.addAll(this.getChildrenName(e, upToChildDepth - 1));
         });
         return names;
      } else {
         return Collections.emptySet();
      }
   }

   public java.util.Set getChildrenNames(String name, int upToChildDepth) {
      Utils.checkNotNull(name, "name");
      Utils.checkArgument(upToChildDepth >= 0, "upToChildDepth must be >= 0");
      Element element = this.findElement(this.getRoot(), name);
      if (element == null) {
         throw new IllegalArgumentException(Utils.format("ExplorerSchema '{}' element '{}' does not exist", this.getClass().getSimpleName(), name));
      } else {
         return this.getChildrenName(element, upToChildDepth);
      }
   }

   public String toString() {
      return "ExplorerSchema{root=" + this.root + '}';
   }

   // $FF: synthetic method
   ExplorerSchema(Object x0) {
      this();
   }

   public static class Set extends Element {
      private final List elements;
      private final boolean recursive;

      private Set(boolean root, String name, String icon, boolean cacheable, boolean recursive, List elements, Map additionaNamesIcons, List attributes) {
         super(root, name, (String)Utils.checkNotNull(icon, "icon"), cacheable, additionaNamesIcons, attributes);
         Utils.checkNotNull(elements, "elements");
         List list = new ArrayList();
         if (recursive) {
            Utils.checkArgument(elements.size() == 0, "elements");
         } else {
            list.addAll(elements);
         }

         this.elements = Collections.unmodifiableList(list);
         this.recursive = recursive;
      }

      public List<Element> getElements() {
         return this.elements;
      }

      public boolean isRecursive() {
         return this.recursive;
      }

      public String toString() {
         return "Set{names='" + this.getName() + '\'' + ", icons='" + this.getIcon() + "', elements ='" + this.elements + '\'' + '}';
      }

      // $FF: synthetic method
      Set(boolean x0, String x1, String x2, boolean x3, boolean x4, List x5, Map x6, List x7, Object x8) {
         this(x0, x1, x2, x3, x4, x5, x6, x7);
      }
   }

   public static class Attribute {
      private final String name;
      private final String label;

      public Attribute(String name, String label) {
         Utils.checkArgument(name != null, "name");
         Utils.checkArgument(label != null, "label");
         this.name = name;
         this.label = label;
      }

      public String getName() {
         return this.name;
      }

      public String getLabel() {
         return this.label;
      }
   }

   public abstract static class Element {
      public static final String NAME_ATTR = "name";
      private final String name;
      private final String icon;
      private final boolean cacheable;
      private final Map additionalNamesIcons;
      private final List attributes;

      protected Element(boolean root, String name, String icon, boolean cacheable, Map<String, String> additionalNamesIcons, List<Attribute> attributes) {
         Utils.checkNotNull(attributes, "attributes");
         Utils.checkArgument(!attributes.isEmpty(), "attributes");
         Utils.checkArgument(attributes.stream().anyMatch((a) -> {
            return a.name.equals("name");
         }), String.format("%s is required", "name"));
         Utils.checkArgument((new HashSet(attributes)).size() == attributes.size(), String.format("Attribute names should be unique: %s", attributes.stream().map((a) -> {
            return a.name;
         }).collect(Collectors.joining(","))));
         this.name = root ? name : this.checkName(name);
         this.icon = icon;
         this.cacheable = cacheable;
         this.additionalNamesIcons = Collections.unmodifiableMap((Map)additionalNamesIcons.entrySet().stream().map((e) -> {
            return new String[]{this.checkName((String)e.getKey()), (String)e.getValue()};
         }).collect(Collectors.toMap((a) -> {
            return a[0];
         }, (a) -> {
            return a[1];
         })));
         this.attributes = Collections.unmodifiableList(attributes);
      }

      String checkName(String name) {
         Utils.checkArgument(ExplorerSchema.WORD_PATTERN.matcher(name).matches(), Utils.format("ExplorerSchema '{}' invalid schema element name '{}', must be a word", this.getClass().getSimpleName(), name));
         return name;
      }

      public List<Attribute> getAttributes() {
         return this.attributes;
      }

      public boolean isCacheable() {
         return this.cacheable;
      }

      public String getName() {
         return this.name;
      }

      public String getIcon() {
         return this.icon;
      }

      public Map getAdditionalNamesIcons() {
         return this.additionalNamesIcons;
      }

      public Optional asAtom() {
         return Optional.ofNullable(this instanceof Atom ? (Atom)this : null);
      }

      public Optional<Set> asSet() {
         return Optional.ofNullable(this instanceof Set ? (Set)this : null);
      }
   }

   public static class ElementBuilder {
      public static LastAtomBuilder atom(String name) {
         return (new ElementBuilder()).createAtomBuilder(name);
      }

      public static LastSetBuilder set(String name) {
         return (new ElementBuilder()).createSetBuilder(name);
      }

      private ElementBuilder() {
      }

      private LastAtomBuilder createAtomBuilder(String name) {
         return new LastAtomBuilder(name);
      }

      private LastSetBuilder createSetBuilder(String name) {
         return new LastSetBuilder(name);
      }

      public static class LastAtomBuilder extends BaseAtomBuilder {
         private LastAtomBuilder(String name) {
            super(name, null);
         }

         public Atom endAtom() {
            return new Atom(((Atom)this.element).getName(), ((Atom)this.element).getIcon(), ((Atom)this.element).isCacheable(), ((Atom)this.element).getAdditionalNamesIcons(), ((Atom)this.element).getAttributes());
         }

         // $FF: synthetic method
         LastAtomBuilder(String x0, Object x1) {
            this(x0);
         }
      }

      public static class LastSetBuilder extends BaseSetBuilder {
         public LastSetBuilder(String name) {
            super(name);
         }

         public Set endSet() {
            return this.build((List)this.builders.stream().map((b) -> {
               return b.element;
            }).collect(Collectors.toList()));
         }
      }

      public static class SetBuilder extends BaseSetBuilder {
         private final Object parent;

         public SetBuilder(Object parent, String name) {
            super(name);
            this.parent = parent;
         }

         public Object endSet() {
            this.element = this.build((List)this.builders.stream().map((b) -> {
               return b.element;
            }).collect(Collectors.toList()));
            return this.parent;
         }
      }

      public static class BaseSetBuilder extends BaseElementBuilder {
         protected final List<BaseElementBuilder> builders = new ArrayList();

         public BaseSetBuilder(String name) {
            super(new Set(false, name, "", true, false, Collections.emptyList(), Collections.emptyMap(), Collections.singletonList(new Attribute("name", "name"))), null);
         }

         public BaseSetBuilder icon(String icon) {
            this.element = new Set(false, ((Set)this.element).getName(), icon, ((Set)this.element).isCacheable(), ((Set)this.element).isRecursive(), Collections.emptyList(), ((Set)this.element).getAdditionalNamesIcons(), ((Set)this.element).getAttributes());
            return this;
         }

         public BaseSetBuilder cacheable(boolean cacheable) {
            this.element = new Set(false, ((Set)this.element).getName(), ((Set)this.element).getIcon(), cacheable, ((Set)this.element).isRecursive(), Collections.emptyList(), ((Set)this.element).getAdditionalNamesIcons(), ((Set)this.element).getAttributes());
            return this;
         }

         public BaseSetBuilder also(String name) {
            return this.also(name, "");
         }

         public BaseSetBuilder also(String name, String icon) {
            this.element = new Set(false, ((Set)this.element).getName(), ((Set)this.element).getIcon(), ((Set)this.element).isCacheable(), ((Set)this.element).isRecursive(), Collections.emptyList(), this.addAdditionalNameIcon(name, icon), ((Set)this.element).getAttributes());
            return this;
         }

         public BaseSetBuilder attribute(String attributeName, String attributeLabel) {
            this.element = new Set(false, ((Set)this.element).getName(), ((Set)this.element).getIcon(), ((Set)this.element).isCacheable(), ((Set)this.element).isRecursive(), Collections.emptyList(), ((Set)this.element).getAdditionalNamesIcons(), this.addAttribute(attributeName, attributeLabel));
            return this;
         }

         public BaseSetBuilder attribute(String attributeName) {
            return this.attribute(attributeName, attributeName);
         }

         public AtomBuilder atom(String name) {
            AtomBuilder atomBuilder = new AtomBuilder(this, name);
            this.builders.add(atomBuilder);
            return atomBuilder;
         }

         public SetBuilder set(String name) {
            SetBuilder elementBuilder = new SetBuilder(this, name);
            this.builders.add(elementBuilder);
            return elementBuilder;
         }

         protected Set build(List elements) {
            return new Set(false, ((Set)this.element).getName(), ((Set)this.element).getIcon(), ((Set)this.element).isCacheable(), ((Set)this.element).isRecursive(), elements, ((Set)this.element).getAdditionalNamesIcons(), ((Set)this.element).getAttributes());
         }
      }

      public static class AtomBuilder extends BaseAtomBuilder {
         private final Object parent;

         private AtomBuilder(Object parent, String name) {
            super(name, null);
            this.parent = parent;
         }

         public Object endAtom() {
            return this.parent;
         }

         // $FF: synthetic method
         AtomBuilder(Object x0, String x1, Object x2) {
            this(x0, x1);
         }
      }

      public abstract static class BaseAtomBuilder extends BaseElementBuilder {
         private BaseAtomBuilder(String name) {
            super(new Atom(name, "", true, new HashMap(), Collections.singletonList(new Attribute("name", "name"))), null);
         }

         public BaseAtomBuilder icon(String icon) {
            this.element = new Atom(((Atom)this.element).getName(), icon, ((Atom)this.element).isCacheable(), ((Atom)this.element).getAdditionalNamesIcons(), ((Atom)this.element).getAttributes());
            return this;
         }

         public BaseAtomBuilder cacheable(boolean cacheable) {
            this.element = new Atom(((Atom)this.element).getName(), ((Atom)this.element).getIcon(), cacheable, ((Atom)this.element).getAdditionalNamesIcons(), ((Atom)this.element).getAttributes());
            return this;
         }

         public BaseAtomBuilder also(String name) {
            return this.also(name, "");
         }

         public BaseAtomBuilder also(String name, String icon) {
            this.element = new Atom(((Atom)this.element).getName(), ((Atom)this.element).getIcon(), ((Atom)this.element).isCacheable(), this.addAdditionalNameIcon(name, icon), ((Atom)this.element).getAttributes());
            return this;
         }

         public BaseAtomBuilder attribute(String attributeName, String attributeLabel) {
            this.element = new Atom(((Atom)this.element).getName(), ((Atom)this.element).getIcon(), ((Atom)this.element).isCacheable(), ((Atom)this.element).getAdditionalNamesIcons(), this.addAttribute(attributeName, attributeLabel));
            return this;
         }

         public BaseAtomBuilder attribute(String attributeName) {
            return this.attribute(attributeName, attributeName);
         }

         // $FF: synthetic method
         BaseAtomBuilder(String x0, Object x1) {
            this(x0);
         }
      }

      public abstract static class BaseElementBuilder {
         protected Element element;

         private BaseElementBuilder(Element element) {
            this.element = element;
         }

         protected List addAttribute(String attributeName, String attributeLabel) {
            Utils.checkNotNull(attributeName, "attributeName");
            Utils.checkArgument(this.element.getAttributes().stream().noneMatch((a) -> {
               return a.name.equals(attributeName);
            }), String.format("%s has already been added to the list of attribute names", attributeName));
            ArrayList attributes = new ArrayList(this.element.getAttributes());
            attributes.add(new Attribute(attributeName, attributeLabel));
            return attributes;
         }

         protected Map addAdditionalNameIcon(String name, String icon) {
            Utils.checkNotNull(name, "name");
            Utils.checkNotNull(icon, "icon");
            Map additionalNamesIcons = new HashMap(this.element.getAdditionalNamesIcons());
            additionalNamesIcons.put(name, icon);
            return additionalNamesIcons;
         }

         // $FF: synthetic method
         BaseElementBuilder(Element x0, Object x1) {
            this(x0);
         }
      }
   }

   public static class Atom extends Element {
      private Atom(String name, String icon, boolean cacheable, Map additionalNames, List attributeNames) {
         super(false, name, (String)Utils.checkNotNull(icon, "icon"), cacheable, additionalNames, attributeNames);
      }

      public String toString() {
         return "Atom{name='" + this.getName() + '\'' + ", icon='" + this.getIcon() + '\'' + '}';
      }

      // $FF: synthetic method
      Atom(String x0, String x1, boolean x2, Map x3, List x4, Object x5) {
         this(x0, x1, x2, x3, x4);
      }
   }

   public static final class None extends ExplorerSchema {
      public static None NONE = new None();

      private None() {
         super(null);
      }
   }
}

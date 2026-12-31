---
description: "Official Instancio reference documentation. Covers core APIs, object generation, selectors, Models, settings, and JUnit integration."
---

## Introduction

### Overview

Instancio is a Java library for generating test objects.
Its main goal is to reduce manual data setup in unit tests.
Its API was designed to be as non-intrusive and as concise as possible, while providing enough flexibility to customise generated objects.
Instancio requires no changes to production code, and it can be used out-of-the-box with zero configuration.

### Project Goals

There are several existing libraries for generating realistic test data, such as addresses, first and last names, and so on.
While Instancio also supports this use case, this is not its goal.
The idea behind the project is that most unit tests do not care what the actual values are.
They just require the _presence of a value_.
Therefore, the main goal of Instancio is simply to generate fully populated objects with random data, including arrays, collections, nested collections, generic types, and so on.
And it aims to do so with as little code as possible to keep the tests concise.

Another goal of Instancio is to make the tests more dynamic.
Since each test run is against random values, the tests become alive.
They cover a wider range of inputs, which might help uncover bugs that may have gone unnoticed with static data.
In many cases, the random nature of the data also removes the need for parameterising test methods.

Finally, Instancio aims to provide reproducible data.
It uses a consistent seed value for each object graph it generates.
Therefore, if a test fails against a given set of inputs, Instancio supports re-generating the same data set in order to reproduce the failed test.


# Instancio Basics

## Creating Objects

The {{Instancio}} class is the entry point to the API.
It provides the following shorthand methods for creating objects.
These can be used when defaults suffice and generated values do not need to be customised.

``` java linenums="1" title="Shorthand methods"
Instancio.create(Class<T> type)
Instancio.create(TypeTokenSupplier<T> supplier)
Instancio.create(Model<T> model)
```

The following builder methods allow chaining additional method calls in order to customise generated values, ignore certain fields, provide custom settings, and so on.

``` java linenums="1" title="Builder API"
Instancio.of(Class<T> type).create()
Instancio.of(TypeTokenSupplier<T> supplier).create()
Instancio.of(Model<T> model).create()
```

The three arguments accepted by these methods can be used for different purposes.
!!! attention ""
    <lnum>1</lnum> Creates an instance by specifying a class; this method should suffice in most cases.<br/>
    <lnum>2</lnum> This method is for creating instances of generic types by supplying a type token.<br/>
    <lnum>3</lnum> Creates an instance using an Instancio {{Model}}, which acts as a template for creating objects (see [Using Models](#using-models)).

``` java linenums="1" title="Examples of create() methods"
// Create by specifying the class
Person person = Instancio.create(Person.class);

// Using type tokens
Pair<String, Long> pair = Instancio.create(new TypeToken<Pair<String, Long>>() {});

Map<Integer, List<String>> map = Instancio.create(new TypeToken<Map<Integer, List<String>>>() {});

// Create from a model of person with the age field ignored
Model<Person> personModel = Instancio.of(Person.class)
    .ignore(field(Person::getAge))
    .toModel();

// Create a person from the model, and additionally ignore the address field
Person personWithoutAgeAndAddress = Instancio.of(personModel)
    .ignore(field(Person::getAddress))
    .create();
```

It should be noted that generic types can also be created using `Instancio.of(Class)` and specifying the type parameters as arguments
to the `withTypeParameters()` method:


``` java linenums="1"
Pair<String, Long> pair = Instancio.of(Pair.class)
    .withTypeParameters(String.class, Long.class)
    .create();
```

However, this approach has a couple of drawbacks: it does not support nested generics, and its usage will produce an "unchecked assignment" warning.

### Creating collections

Collections can be created using one of the following methods.
These methods create a collection of random size, between 2 and 6 elements, inclusive:

``` java linenums="1" title="Collections API: using Class"
Instancio.createList(Class<T> elementType)
Instancio.createSet(Class<T> elementType)
Instancio.createMap(Class<K> keyType, Class<V> valueType)
```

In addition, there is a builder API for creating a collection of a specified size.
The builder API also supports customising properties of collection elements.

``` java linenums="1" title="Collections builder API: using Class"
Instancio.ofList(Class<T> elementType).create()
Instancio.ofSet(Class<T> elementType).create()
Instancio.ofMap(Class<K> keyType, Class<V> valueType).create()
```

If the element is a generic type, the following methods can be used instead:

``` java linenums="1" title="Collections builder API: using TypeToken"
Instancio.ofList(TypeTokenSupplier<T> elementType).create()
Instancio.ofSet(TypeTokenSupplier<T> elementType).create()
Instancio.ofMap(TypeTokenSupplier<K> keyType, TypeTokenSupplier<V> valueType).create()
```

In addition, `ofList()` and `ofSet()` can be used to create collections
from models:

``` java linenums="1" title="Collections builder API: using Model"
Instancio.ofList(Model<T> elementModel).create()
Instancio.ofSet(Model<T> elementModel).create()
```

```java linenums="1" title="Examples"
List<Person> list = Instancio.createList(Person.class);

List<Person> list = Instancio.ofList(Person.class).size(10).create();

List<Pair<String, Integer>> list = Instancio.ofList(new TypeToken<Pair<String, Integer>>() {}).create();

Map<UUID, Address> map = Instancio.ofMap(UUID.class, Address.class).size(3)
    .set(field(Address::getCity), "Vancouver")
    .create();

// Create from a model
Model<Person> personModel = Instancio.of(Person.class)
    .ignore(field(Person::getAge))
    .toModel();

Set<Person> set = Instancio.ofSet(personModel).size(5).create();
```

Specifying the collection size is optional.
If no size is specified, a collection of random size (between 2 and 6 inclusive) will be generated.

### Creating `record` and `sealed` Classes

Instancio version `1.5.0` introduced support for creating

 - `record` classes when run on Java 16+, and
 - `sealed` classes when run on Java 17+.

This uses the same API as described above for creating regular classes.

### Creating a Stream of Objects

Instancio also provides methods for creating a `Stream` of objects.
The `stream()` methods return an infinite stream of distinct fully-populated instances.
Similarly to the `create()` methods, these have a shorthand form if no customisations are needed:

``` java linenums="1" title="Shorthand methods"
Instancio.stream(Class<T> type)
Instancio.stream(TypeTokenSupplier<T> supplier)
```

as well as the builder API that allows customising generated values:

``` java linenums="1" title="Stream Builder API"
Instancio.of(Class<T> type).stream()
Instancio.of(TypeTokenSupplier<T> supplier).stream()
```

The following are a couple of examples of using streams. Note the calls to `limit()`,
which are required to avoid an infinite loop.

``` java linenums="1" title="Examples of stream() methods" hl_lines="2 8"
List<Person> personList = Instancio.stream(Person.class)
    .limit(3)
    .collect(Collectors.toList());

Map<UUID, Person> personMap = Instancio.of(new TypeToken<Person>() {})
    .ignore(all(field(Person::getAge), field(Person::getAddress)))
    .stream()
    .limit(3)
    .collect(Collectors.toMap(Person::getUuid, Function.identity()));
```

!!! warning "Since returned streams are infinite, `limit()` _must_ be called to avoid an infinite loop."

### Creating Blank Objects

!!! info "Experimental API `@since 4.7.0`"

In addition to creating fully-populated objects, Instancio provides
an API for creating blank objects using the following methods:

``` java title="Shorthand method"
Instancio.createBlank(Class<T> type)
```

``` java title="Builder API"
Instancio.ofBlank(Class<T> type).create()
```

Blank objects have value fields (such as strings, numbers, dates) set to `null`
and nested POJO references initialised to blank POJOs.
The following is a simple example that assumes a `Person` class with
a `name` and `address` fields:

``` java linenums="1" title="Examples of creating blank objects"
Person person = Instancio.createBlank(Person.class);

// Output:
// Person[name=null, address=Address[street=null, city=null, country=null]]

Person person = Instancio.ofBlank(Person.class)
    .set(field(Address::getCountry), "Canada")
    .create();

// Output:
// Person[name=null, address=Address[street=null, city=null, country=Canada]]
```

See the documentation for [`setBlank(TargetSelector)`](#using-setblank) method
for more details on blank objects.

### Creating Simple Values

Instancio offers the `Instancio.gen()` method to generate simple value types
like strings, numbers, and dates. This method serves as the entry point for
accessing built-in generators. All generators available through `Instancio.gen()`
implement the {{ ValueSpec }} interface, which provides the following methods:

| Method           | Description                                                         |
|------------------|---------------------------------------------------------------------|
| `get()`          | generates a single value                                            |
| `list(int size)` | generates a list of values of given size                            |
| `stream()`       | generates an infinite stream of values (requires calling `limit()`) |
| `map(Function)`  | returns the value after applying the function                       |
| `nullable()`     | indicates that a `null` may be generated                            |


```java linenums="1" title="Usage examples"
URL url = Instancio.gen().net().url().get();

URI uri = Instancio.gen().net().uri().nullable().get();

String randomChoice = Instancio.gen().oneOf("foo", "bar", "baz").get();

List<LocalDate> dates = Instancio.gen().temporal().localDate().future().list(5);

List<String> uuids = Instancio.gen().text().uuid().upperCase().withoutDashes().list(5);
```

!!! info "See [Built-in Generators](#built-in-generators) for a list of available generators"

## Populating Existing Objects

!!! info "Experimental API `@since 5.3.0`"

Instancio allows populating existing object instances with randomly generated values using the following method:

```java title="Shorthand method"
Instancio.fill(Object)
```

This is a `void` method that modifies the provided object instance.
Additionally, the following method offers a builder API for customising how the object is populated:

```java title="Builder API"
Instancio.ofObject(Object).fill()
```

By default, only fields that are `null` or primitive fields with default values are populated.
Existing non-null fields and primitive fields with non-default values remain unchanged.

Consider the following example class (getters and setters omitted for brevity):

```java linenums="1"
class Person {
    private String name;
    private String email;
    private LocalDate dateOfBirth;
}
```

Suppose we have a `Person` instance with some fields already initialized.
The remaining fields can be populated as follows:

```java linenums="1" hl_lines="4 7"
Person person = new Person();
person.setDateOfBirth(LocalDate.of(1980, 12, 31));

Instancio.fill(person);

// Sample output:
// Person[name=VCNSOU email=ONVERFS, dateOfBirth=1980-12-31]
```
!!! attention ""
    <lnum>4,7</lnum> The `fill()` method fills the object with random data while preserving the initialized `dateOfBirth` field.<br/>

Similarly, you can use the builder API to customise the generated data:

```java linenums="1" hl_lines="4-6"
Person person = new Person();
person.setDateOfBirth(LocalDate.of(1980, 12, 31));

Instancio.ofObject(person)
    .generate(field(Person::getEmail), gen -> gen.net().email())
    .fill();

// Sample output:
// Person[name=VCNSOU, email=fphna@mph.org, dateOfBirth=1980-12-31]
```
!!! attention ""
    <lnum>4</lnum> Use the builder API for populating objects.<br/>
    <lnum>5</lnum> Customise the `email` field.<br/>
    <lnum>6</lnum> Invoke the `fill()` to fill the object with data.<br/>

The object being populated must meet the following requirements:

- It must not be a parameterized type, except for `java.util.Collection` or `java.util.Map`.
- Collections and maps must not be empty.

While this method can populate fields within elements of a collection, it does **not**:

- Add new elements to the collection.
- Replace `null` elements with non-null values.

As a result, initialised collections retain their original size
unless explicitly replaced with a new collection instance using a selector.

### Fill Types

Instancio supports three fill types, represented by the {{FillType}} enum:

- `APPLY_SELECTORS`

    Populates the object only based on specified selectors.
    This ensures that only the fields explicitly targeted
    by selectors are modified. Other fields remain unchanged.

- `POPULATE_NULLS`

    Populates all `null` fields with random values and applies any
    specified selectors. This includes the behaviour of
    `APPLY_SELECTORS` and adds population of `null` fields

- `POPULATE_NULLS_AND_DEFAULT_PRIMITIVES` (default behaviour)

    Populates both `null` fields and primitive fields containing default values.
    This combines the behaviour of `POPULATE_NULLS`
    with additional handling for default primitive values.

The default fill type can be customised in the following ways:

- By using the {{withFillType}} method.
- Via {{Settings}}, using the `Keys.FILL_TYPE` key.


## Selectors

Selectors are used to target fields and classes, for example in order to customise generated values.
Instancio supports different types of selectors, all of which implement the {{TargetSelector}} interface.
These types are:

- [regular selectors](#regular-selectors)
- [method reference selector](#method-reference-selector)
- [predicate selectors](#predicate-selectors)
- [convenience selectors](#convenience-selectors)
- [setter selectors](#setter-selectors)
- [element selectors](#element-selectors)


!!! info "All selectors can be created using static methods from the {{Select}} class."
    The following examples assume `import org.instancio.Select`

#### Regular selectors

Regular selectors are for precise matching: they can only match a single field or a single type.

``` java linenums="1"
Select.field(String fieldName)
Select.field(Class<?> declaringClass, String fieldName)
Select.all(Class<?> type)
```
!!! attention ""
    <lnum>1</lnum> Selects the field by name, declared in the class being created.<br/>
    <lnum>2</lnum> Selects the field by name, declared in the specified class.<br/>
    <lnum>3</lnum> Selects the specified class, including fields and collection elements of this type.<br/>

```java title="Examples"
Select.field(Person.class, "name") // Person.name
Select.all(Set.class)
```

`Select.field()` is matched based on the exact field name.
If a field with the specified name does not exist, an error will be thrown.
`Select.all()` is matched using `Class` equality, therefore matching does not include subtypes.

#### Method reference selector

This selector uses method references to match fields.

``` java linenums="1"
Select.field(GetMethodSelector<T, R> methodReference)
```

```java title="Example"
Select.field(Person::getName)
```

Internally, method reference is converted to a regular field selector,
equivalent to `Select.field(Class<?> declaringClass, String fieldName)`.
This is done by mapping the method name to the corresponding field name.
The mapping logic supports the following naming conventions:

 - Java beans - where getters are prefixed with `get` and, in case of booleans, `is`.
 - Java record - where method names match field names exactly.

For example, all the following combinations of field and method names are supported:

|Method name  |Field name  | Example                                                                          |
|-------------|------------|----------------------------------------------------------------------------------|
|`getName()`  | `name`     | `Select.field(Person::getName)`  -&gt; `Select.field(Person.class, "name")`      |
|`name()`     | `name`     | `Select.field(Person::name)`  -&gt; `Select.field(Person.class, "name")`         |
|`isActive()` | `active`   | `Select.field(Person::isActive)`  -&gt; `Select.field(Person.class, "active")`   |
|`isActive()` | `isActive` | `Select.field(Person::isActive)`  -&gt; `Select.field(Person.class, "isActive")` |

For methods that follow other naming conventions, or situations where no method is available, regular field selectors can be used instead.

!!! info "Regular selector definition"
    From here on, the definition of *regular selectors* also includes method reference selectors.

##### Kotlin method reference selector

Since version `6.0.0`, Instancio provides the `instancio-kotlin` module with a first-class Kotlin API.
Among other things, it includes the `KSelect` class with native support for Kotlin property references.
See [Kotlin API](kotlin.md) for details.

#### Predicate selectors

Predicate selectors allow for greater flexibility in matching fields and classes.
These use a plural naming convention: `fields()` and `types()`.

``` java linenums="1"
Select.fields(Predicate<Field> fieldPredicate)
Select.types(Predicate<Class<?>> classPredicate)
```

!!! attention ""
    <lnum>1</lnum> Selects all fields matching the predicate.<br/>
    <lnum>2</lnum> Selects all types matching the predicate.<br/>

``` java title="Examples"
Select.fields(field -> field.getName().contains("date"))
Select.types(klass -> Collection.class.isAssignableFrom(klass))
```

Unlike regular selectors, these can match multiple fields or types.
For example, they can be used to match all fields declared by a class, or all classes within a package.
They can also be used to match a certain type, including its subtypes.

#### Convenience selectors

Convenience selectors provide syntactic sugar built on top of regular and predicate selectors.

``` java linenums="1"
Select.all(GroupableSelector... selectors)
Select.allStrings()
Select.allInts()
Select.fields()
Select.types()
Select.root()
```
!!! attention ""
    <lnum>1</lnum> For combining multiple selectors.<br/>
    <lnum>2</lnum> Equivalent to `Select.all(String.class)`.<br/>
    <lnum>3</lnum> Equivalent to `Select.all(Select.all(int.class), Select.all(Integer.class))`.<br/>
    <lnum>4</lnum> Builder for constructing `Predicate<Field>` selectors.<br/>
    <lnum>5</lnum> Builder for constructing `Predicate<Class<?>>` selectors.<br/>
    <lnum>6</lnum> Selects the root, that is, the object being created.<br/>

!!! info "The `Select.allXxx()` methods such as `Select.allInts()`, are available for all core types."

- **`Select.all(GroupableSelector... selectors)`**

This method can be used for grouping multiple selectors, allowing for more concise code as shown below.

``` java
Select.all(
    Select.field(Address::getCity),
    Select.field(Address.class, "postalCode"),
    Select.all(Phone.class))
```

- **`Select.fields()`** and **`Select.types()`**

These selectors provide a builder API for constructing predicate selectors. 
For example, the following selector matches `Long` fields annotated with `@Id`

``` java
Select.fields().ofType(Long.class).annotated(Id.class)
```

which is equivalent to using the following predicate:

``` java
Select.fields(f -> f.getType() == Long.class && f.getDeclaredAnnotation(Id.class) != null)
```

- **`Select.root()`**

This method selects the root object. The following snippet creates nested lists,
where the outer list and inner lists have different sizes:

``` java linenums="1" hl_lines="2"
List<List<String>> result = Instancio.of(new TypeToken<List<List<String>>>() {})
    .generate(Select.root(), gen -> gen.collection().size(outerListSize))
    .generate(Select.all(List.class), gen -> gen.collection().size(innerListSize))
    .create();
```

In this case, `Select.all(List.class)` matches all lists except the outer list,
because `Select.root()` selector has higher precedence than other selectors.

#### Setter selectors

!!! info "Setter selectors are available since version `4.0.0`"

Setter selectors allow targeting setter methods.
These selectors can only be used if [Method Assignment](#assignment-settings) is enabled.

``` java linenums="1"
Select.setter(String methodName)
Select.setter(Class<?> declaringClass, String methodName)
Select.setter(Class<?> declaringClass, String methodName, Class<?> parameterType)
```
!!! attention ""
    <lnum>1</lnum> Selects the setter by name, declared in the class being created.<br/>
    <lnum>2</lnum> Selects the setter by name, declared in the specified class.<br/>
    <lnum>3</lnum> Selects the setter by name and parameter type, declared in the specified class (for overloaded methods).<br/>

!!! warning "Parameter type must be specified for overloaded methods."
    Omitting the parameter type will lead to undefined behaviour.

```java title="Examples"
Select.setter(Person.class, "setName")
Select.setter(Pojo.class, "setValue", String.class) // Pojo.setValue(String)
Select.setter(Pojo.class, "setValue", Long.class)   // Pojo.setValue(Long)
```

In addition, a setter can be selected using the method reference selector:

``` java linenums="1"
Select.setter(SetMethodSelector<T, U> methodReference)
```

```java title="Example"
Select.setter(Person::setName)
```

#### Element selectors

!!! info "Experimental API `@since 6.0.0`"

Element selectors allow targeting specific elements of a collection or array.
The entry point is the `Select.elementOf(TargetSelector)` method, which targets a collection or array.
It supports the following usage patterns for targeting elements:

``` java linenums="1"
Select.elementOf(TargetSelector containerSelector)
Select.elementOf(TargetSelector containerSelector).at(int index)
Select.elementOf(TargetSelector containerSelector).at(int... indices)
Select.elementOf(TargetSelector containerSelector).first()
Select.elementOf(TargetSelector containerSelector).last()
Select.elementOf(TargetSelector containerSelector).range(int startInclusive, int endInclusive)
Select.elementOf(TargetSelector containerSelector).except(int... indices)
```
!!! attention ""
    <lnum>1</lnum> Selects all elements.<br/>
    <lnum>2</lnum> Selects element at given index.<br/>
    <lnum>3</lnum> Selects elements at given indices.<br/>
    <lnum>4</lnum> Selects first element - syntactic sugar for `at(0)`.<br/>
    <lnum>5</lnum> Selects last element - syntactic sugar for `at(size - 1)`.<br/>
    <lnum>6</lnum> Selects elements in the given range.<br/>
    <lnum>7</lnum> Selects all elements except given indices.<br/>

All of the above methods can be followed up with `field()` or `target()` to target specific
fields or types within selected elements:

``` java linenums="1"
Select.elementOf(TargetSelector containerSelector).field(GetMethodSelector<T, R> methodReference)
Select.elementOf(TargetSelector containerSelector).first().field(GetMethodSelector<T, R> methodReference)
Select.elementOf(TargetSelector containerSelector).at(1, 3, 7).target(TargetSelector selector)
```
!!! attention ""
    <lnum>1</lnum> Selects given field across all elements.<br/>
    <lnum>2</lnum> Selects given field of the first element only.<br/>
    <lnum>3</lnum> Selects given target of elements with indices 1, 3, and 7.<br/>

To illustrate with examples we will assume the following classes:

```java
enum OrderStatus { CREATED, SUBMITTED, SHIPPED, DELIVERED }
record Order(OrderStatus status) {}
record Customer(List<Order> orders) {}
```

To set a whole element at a specific index:

```java title="Example" linenums="1"
Customer customer = Instancio.of(Customer.class)
    .set(elementOf(Customer::orders).at(3), new Order(OrderStatus.SHIPPED))
    .create();
```

The next example creates a customer with `SHIPPED` orders at indices 3 and 5, and `DELIVERED`
order at index 8. All other orders, if any, will have the `CREATED` status. Since `elementOf` selectors
have higher precedence, they will override `all(OrderStatus.class)` regardless of declaration order.

```java title="Example" linenums="1" hl_lines="4"
Customer customer = Instancio.of(Customer.class)
    .set(elementOf(Customer::orders).at(3, 5).field(Order::status), OrderStatus.SHIPPED)
    .set(elementOf(Customer::orders).at(8).field(Order::status), OrderStatus.DELIVERED)
    .set(all(OrderStatus.class), OrderStatus.CREATED)
    .create();
```

By default, Instancio generates collections of random size between
`Keys.COLLECTION_MIN_SIZE` and `Keys.COLLECTION_MAX_SIZE` (the default values are 2 and 6, respectively).
When `elementOf(list).at(index)` references an index beyond the generated collection size,
Instancio will automatically widen the collection so that the index is in range
(at least `index + 1` elements). Therefore the previous example will produce a list of orders of size 9.

Automatic widening is overridden if a custom collection size is specified via a selector.
For example, the following usage will result in an error:

```java title="Example" linenums="1" hl_lines="2 3"
Customer customer = Instancio.of(Customer.class)
    .size(field(Customer::orders), 5)
    .set(elementOf(Customer::orders).at(8).field(Order::status), OrderStatus.DELIVERED)
    .create();
```
!!! attention ""
    <lnum>2</lnum> explicit collection size of `5` takes priority over the `elementOf` index.<br/>
    <lnum>3</lnum> Specifying index `8` will produce an error.<br/>

Unlike the other index methods, `except()` does **not** widen the collection.
It selects all existing elements other than those at the given indices, and any excluded
index beyond the collection size is silently ignored:

```java title="Example" linenums="1"
Customer customer = Instancio.of(Customer.class)
    .set(elementOf(Customer::orders).except(0).field(Order::status), OrderStatus.SHIPPED)
    .create();
```
!!! attention ""
    Sets every order except the first to `SHIPPED`. The first order keeps its randomly
    generated status (which may also happen to be `SHIPPED`), and the collection
    remains at its randomly generated size.<br/>

### Selector Precedence

Selector precedence rules apply when multiple selectors match a field or class:

- Regular selectors have higher precedence than predicate selectors.
- Field selectors have higher precedence than type selectors.
- Element selectors have higher precedence than regular and predicate selectors.

Consider the following example:

``` java linenums="1"
Address address = Instancio.of(Address.class)
    .set(Select.allStrings(), "foo")
    .set(Select.field("city"), "bar")
    .create();
```

This will produce an address object with all strings set to "foo". However, since field selectors
have higher precedence, the city will be set to "bar".

In the following example, the city will also be set to "bar" because the predicate `Select.fields()` selector
has lower precedence than the regular `Select.field()` selector:

``` java linenums="1"
Address address = Instancio.of(Address.class)
    .set(Select.fields().named("city"), "foo")
    .set(Select.field("city"), "bar")
    .create();
```

#### Multiple matching selectors

When more than one selector matches a given target, then the last selector wins.
This rule applies to both, regular and predicate selectors.

In the case of regular selectors, if the two are identical, the last selector simply
replaces the first (internally, regular selectors are stored as `Map` keys).

``` java linenums="1"
Address address = Instancio.of(Address.class)
    .set(Select.field(Address.class, "city"), "foo")
    .set(Select.field(Address.class, "city"), "bar") // wins!
    .create();
```

Predicate selectors, on the other hand, are stored as a `List` and evaluated
sequentially starting from the last entry.

``` java linenums="1"
Address address = Instancio.of(Address.class)
    .set(Select.fields().named("city"), "foo")
    .set(Select.fields().named("city"), "bar") // wins!
    .lenient()
    .create();
```

In this particular example, the first entry remains unused,
which would cause an unused selector error.
Therefore `lenient()` mode must be enabled to prevent the error
(see [Selector Strictness](#selector-strictness)).

### Selector Scopes

Selectors provide the `within(Scope... scopes)` method for fine-tuning the targets selectors should be applied to.
Instancio supports two types of scope:

- Class-level scope: narrows down a selector to the specified class.
- Field-level scope: narrows down a selector to the specified field of the target class.
- Predicate scope: narrows down a selector using a field or class predicate.

To illustrate how scopes work we will assume the following structure for the `Person` class
(getters and setters omitted).

``` java
class Person {
    String name;
    Address homeAddress;
    Address workAddress;
}

class Address {
    String street;
    String city;
    List<Phone> phoneNumbers;
}

class Phone {
    String areaCode;
    String number;
}
```

Note that the `Person` class has two `Address` fields.
Selecting `field(Address::getCity)` would target both addresses, `homeAddress` and `workAddress`.
Without scopes, it would not be possible to set the two cities to different values.
Using scopes solves this problem:

``` java linenums="1" title="Creating scope using toScope() method"
Scope homeAddress = Select.field(Person::getHomeAddress).toScope();
Scope workAddress = Select.field(Person::getWorkAddress).toScope();

Person person = Instancio.of(Person.class)
    .set(Select.field(Address::getCity).within(homeAddress), "foo")
    .set(Select.field(Address::getCity).within(workAddress), "bar")
    .create();
```

For more complex class structures, multiple scopes can be specified using `within(Scope...)` method.
When specifying multiple scopes, the order is important: from outermost to innermost scope.
Additional examples are provided below.

#### Creating scopes

Scopes can be created using:

- `Select.scope()` static methods in the {{Select}} class
- `Selector.toScope()` method provided by selectors

The first approach requires specifying the target class and, for field-level scopes, the name of the field:

``` java linenums="1"
Select.scope(Class<?> targetClass)
Select.scope(Class<?> targetClass, String field)
Select.scope(GetMethodSelector<T, R> methodReference)
Select.scope(Selector selector)
```

``` java title="Examples"
Select.scope(Phone.class);
Select.scope(Person.class, "homeAddress");
Select.scope(Person::getHomeAddress);
Select.scope(type -> type == Address.class);
```

The second approach is to create scopes from selectors using the `toScope()` method.

``` java linenums="1"
Select.all(Class<T> targetClass).toScope()
Select.field(Class<T> targetClass, String field).toScope()
Select.field(GetMethodSelector<T, R> methodReference).toScope()
Select.fields(Predicate<Field> predicate).toScope()
Select.types(Predicate<Class> predicate).toScope()
```

``` java title="Examples"
Select.all(Phone.class).toScope();
Select.field(Person.class, "homeAddress").toScope();
Select.field(Person::getHomeAddress).toScope();
Select.fields(field -> field.getName().equals("id")).toScope();
Select.types(type -> type == Address.class).toScope();
```

#### Examples of using scopes

To start off, without using scopes we can set all strings to the same value.
For example, the following snippet will set each string field of each class to "foo".

``` java linenums="1" title_mode="html" title="Set all strings to &quot;Foo&quot;"
Person person = Instancio.of(Person.class)
    .set(Select.allStrings(), "foo")
    .create();
```

Using `within()` we can narrow down the scope of the `allStrings()` selector as shown in the following examples.
For brevity, `Instancio.of(Person.class)` is omitted.


``` java title="Set all strings in all Address instances; this includes Phone instances as they are contained within addresses"
Select.allStrings().within(scope(Address.class))
```

``` java title="Set all strings contained within lists (matches all Phone instances in our example)"
Select.allStrings().within(scope(List.class))
```

``` java title="Set all strings in Person.homeAddress address object"
Select.allStrings().within(scope(Person.class, "homeAddress"))
```

Using `within()` also allows specifying multiple scopes. Scopes must be specified top-down, starting from the outermost to the innermost.

``` java title="Set all strings of all Phone instances contained within Person.workAddress field"
Select.allStrings().within(scope(Person::getWorkAddress), scope(Phone.class))
```

The `Person.workAddress` object contains a list of phones, therefore `Person.workAddress` is the outermost scope and is specified first.
`Phone` class is the innermost scope and is specified last.

The final examples illustrate the creation of scope objects from regular selectors.
The following examples are equivalent to each other:

``` java title="Equivalent ways of creating scopes based on field"
Select.allStrings().within(scope(Person.class, "homeAddress"))

Select.allStrings().within(scope(Person::getHomeAddress))

Select.allStrings().within(field(Person.class, "homeAddress").toScope())

Select.allStrings().within(field(Person::getHomeAddress).toScope())
```

``` java title="Equivalent ways of creating scopes based on class"
Select.allStrings().within(scope(Person.class))

Select.allStrings().within(all(Person.class).toScope())
```

### Selector Depth

Regular and predicate selectors can also be narrowed down by specifying target's depth.
Depth can be specified as an integer value, which matches targets at exactly that depth:

``` java linenums="1"
Select.all(Class<T> targetClass).atDepth(int depth)
Select.field(Class<T> targetClass, String field).atDepth(int depth)
Select.field(GetMethodSelector<T, R> methodReference).atDepth(int depth)

Select.fields(Predicate<Field> fieldPredicate).atDepth(int depth)
Select.types(Predicate<Class> typePredicate).atDepth(int depth)
```

or as a predicate, for example, to match a range of depths:

``` java linenums="1"
Select.all(Class<T> targetClass).atDepth(Predicate<Integer> depthPredicate)
Select.field(Class<T> targetClass, String field).atDepth(Predicate<Integer> depthPredicate)
Select.field(GetMethodSelector<T, R> methodReference).atDepth(Predicate<Integer> depthPredicate)

Select.fields(Predicate<Field> fieldPredicate).atDepth(Predicate<Integer> depthPredicate)
Select.types(Predicate<Class> typePredicate).atDepth(Predicate<Integer> depthPredicate)
```

We will use the following class structure for the examples:

```java
Depth       Class
----------------------
  0         Root
            /  \
  1        A    B
              / | \
  2          A  A  C
                  / \
  3              A   D
                      \
  4                    A
```

where the classes are defined as:

```java
record Root(A a, B b) {}
record A(String value) {}
record B(A a1, A a2, C c) {}
record C(A a, D d) {}
record D(A a) {}
```

In the first few examples, we will target class `A` at different levels:

``` java title_mode="html" title="Select the <code>A</code> at depth 1"
Root root = Instancio.of(Root.class)
    .set(Select.all(A.class).atDepth(1), new A("Hello!"))
    .create();

=> Root[a=A[value="Hello!"], b=B[a1=A[value="BRHD"], a2=A[value="AVBMJRP"], c=C[a=A[value="PZK"], d=D[a=A[value="AQVXCT"]]]]]
```

Similar to the above, but omitting `Instancio.of()` for brevity:

``` java title_mode="html" title="Select the two <code>A</code> nodes at depth 2"
Select.all(A.class).atDepth(2)

=> Root[a=A[value="FNPI"], b=B[a1=A[value="Hello!"], a2=A[value="Hello!"], c=C[a=A[value="IDLOM"], d=D[a=A[value="QXPW"]]]]]
```

``` java title_mode="html" title="Select the <code>A</code> nodes at depths 3 and 4 (and beyond, if any)"
Select.types().of(A.class).atDepth(depth -> depth > 2)

=> Root[a=A[value="MWAASZU"], b=B[a1=A[value="ODSRTG"], a2=A[value="TDG"], c=C[a=A[value="Hello!"], d=D[a=A[value="Hello!"]]]]]
```

``` java title_mode="html" title="Select all (four) <code>A</code> nodes reachable from <code>B</code>"
Select.all(A.class).within(scope(B.class))

=> Root[a=A[value="GNDUXU"], b=B[a1=A[value="Hello!"], a2=A[value="Hello!"], c=C[a=A[value="Hello!"], d=D[a=A[value="Hello!"]]]]]
```

The next two examples are targeting `allStrings()`, therefore the value is being set to `"Hello!"` instead of `new A("Hello!")`.
This snippet targets all strings that are reachable from class `A`, but only if class `A` is at depth `3`.

``` java title_mode="html" title="Select all Strings reachable from <code>A</code> nodes at depth 3" linenums="1" hl_lines="2"
Root root = Instancio.of(Root.class)
    .set(Select.allStrings().within(all(A.class).atDepth(3).toScope()), "Hello!")
    .create();

=> Root[a=A[value="SERWVQV"], b=B[a1=A[value="PTF"], a2=A[value="CHZP"], c=C[a=A[value="Hello!"], d=D[a=A[value="TTI"]]]]]
```
!!! attention ""
    <lnum>2</lnum> When a selector `atDepth(N)` is converted to `toScope()`, the scope matches targets at depth `N` only.
    The `A` at depth `4` is not matched.

To match `A` nodes at depth `3` or greater, specify the depth as a predicate:

``` java title_mode="html" title="Select all Strings reachable from <code>A</code> nodes at depth 3 or greater"
Select.allStrings().within(all(A.class).atDepth(depth -> depth >= 3).toScope())

=> Root[a=A[value="MSJEONL"], b=B[a1=A[value="XRBFYZAZDT"], a2=A[value="DVXUCU"], c=C[a=A[value="Hello!"], d=D[a=A[value="Hello!"]]]]]
```

!!! note ""
    Prior to version `6.0.0`, a regular selector such as `all(A.class).atDepth(N)` converted using `toScope()`
    matched targets at depth `N` or greater, whereas predicate selectors matched depth `N` only.
    Both now match depth `N` only.


The final example is targeting the field `A.value` but only within the `a1` field of class `B`:

``` java title_mode="html" title="Select <code>A.value</code> of the <code>a1</code> field"
Select.field(A::value).within(field(B::a1).toScope())

=> Root[a=A[value="DBOS"], b=B[a1=A[value="Hello!"], a2=A[value="KFBWJL"], c=C[a=A[value="VLTNXF"], d=D[a=A[value="CDV"]]]]]
```


### Selector Strictness

#### Strict Mode

Instancio supports two modes: strict and lenient, an idea inspired by Mockito's highly useful strict stubbing feature.

In strict mode, unused selectors will trigger an error. In lenient mode, unused selectors are simply ignored.
By default, Instancio runs in strict mode. This is done for the following reasons:

- to eliminate errors in data setup
- to simplify fixing tests after refactoring
- to keep test code clean and maintainable

##### Eliminate errors in data setup

An unused selector could indicate an error in the data setup.
As an example, consider populating the following POJO:

``` java linenums="1" hl_lines="2 6"
class SamplePojo {
    SortedSet<String> values;
}

SamplePojo pojo = Instancio.of(SamplePojo.class)
    .generate(Select.all(Set.class), gen -> gen.collection().size(10))
    .create();
```

At first glance, we might expect a `Set` of size 10 to be generated.
However, since the field is declared as a `SortedSet` and the class selector
targets `Set`, the `generate()` method will not be applied. 

Since `Select.all(Set.class)` did not match any target, Instancio produces an error:

```
org.instancio.exception.UnusedSelectorException:

 -> Unused selectors in generate(), set(), or supply():
 1: all(Set)
```

Without being aware of this detail, it is easy to make this kind of error and face unexpected results
even with a simple class like the above. It gets trickier when generating more complex classes.
Strict mode helps reduce this type of error.

##### Simplify fixing tests after refactoring

Refactoring always causes tests to break to some degree. As classes and fields get reorganised and renamed,
tests need to be updated to reflect the changes. Assuming there are existing tests utilising Instancio,
running tests in strict mode will quickly highlight any problems in data setup caused by refactoring.

##### Keep test code clean and maintainable

Last but not least, it is important to keep tests clean and maintainable. Test code should be treated
with as much care as production code. Keeping the tests clean and concise makes them easier to maintain.

#### Lenient Mode

While strict mode is highly recommended, Instancio provides a few options to disable
checking for unused selectors. The following are the possible options, with the least recommended last: 

1. At selector level, by marking an individual selector as lenient
2. At object level, by treating all selectors as lenient
3. Via {{Settings}}
4. Globally via `instancio.properties`

The first option is shown below, where the selector is marked as `lenient()`:

```java title="Marking an individual selector as lenient"
Person person = Instancio.of(Person.class)
    .set(Select.fields().named("someFieldThatMayNotExist").lenient(), "some value")
    .create();
```

The second option is to enable lenient mode for all selectors:

``` java title="Setting lenient mode using the builder API"
Person person = Instancio.of(Person.class)
    .set(Select.fields().named("someFieldThatMayNotExist"), "some value")
    .set(Select.fields().named("anotherFieldThatMayNotExist"), "another value")
    .lenient()
    .create();
```

Alternatively, lenient mode can be enabled using `Settings`:

``` java title_mode="html" title="Setting lenient mode using <code>Settings</code>"
Settings settings = Settings.create()
    .set(Keys.MODE, Mode.LENIENT);

Person person = Instancio.of(Person.class)
    .withSettings(settings)
    // snip... same selectors as above
    .create();
```

Lastly, lenient mode can also be enabled globally using [`instancio.properties`](#overriding-settings-using-a-properties-file).
This is the least recommended option.

``` java title_mode="html" title="Setting lenient mode using <code>instancio.properties</code>"
mode=LENIENT
```

## Customising Objects

Properties of an object created by Instancio can be customised using

- [`generate()`](#using-generate)
- [`set()`](#using-set)
- [`supply()`](#using-supply)

methods defined in the {{InstancioApi}} class.

!!! info "For brevity, the following examples assume a static import for selectors `import static org.instancio.Select.*`"


### Using `generate()`

The `generate()` method provides access to built-in generators for core types from the JDK,
such as strings, numeric types, dates, arrays, collections, and so on.
It allows modifying generation parameters for these types in order to fine-tune the data.
The usage is shown in the following example, where the `gen` parameter (of type {{Generators}})
exposes the available generators to simplify their discovery using IDE auto-completion.

``` java linenums="1" title="Example of using generate()"
Person person = Instancio.of(Person.class)
    .generate(field(Person::getAge), gen -> gen.ints().range(18, 65))
    .generate(field(Person::getPets), gen -> gen.array().length(3))
    .generate(field(Phone.class, "number"), gen -> gen.text().pattern("#d#d#d-#d#d-#d#d"))
    .create();
```

Below is another example of customising a `Person`.
For instance, if the  `Person` class has a field `List<Phone>`, by default Instancio would use `ArrayList` as the implementation.
Using the collection generator, this can be overridden by specifying the type explicitly:

``` java linenums="1" title="Example: customising a collection"
Person person = Instancio.of(Person.class)
    .generate(field(Person::getPhoneNumbers), gen -> gen.collection().minSize(3).subtype(LinkedList.class))
    .generate(field(Phone.class, "countryCode"), gen -> gen.oneOf("+33", "+39", "+44", "+49"))
    .create();
```

Each generator provides methods applicable to the type it generates, for example:

- `gen.string().minLength(3).allowEmpty().nullable()`
- `gen.map().size(5).nullableValues().subtype(TreeMap.class)`
- `gen.temporal().localDate().future()`
- `gen.longs().min(Long.MIN_VALUE)`
- `gen.enumOf(MyEnum.class).excluding(MyEnum.FOO, MyEnum.BAR)`

!!! info "See [Built-in Generators](#built-in-generators) for a list of available generators"

In addition, most generators can also map values to a different type.
For example, the following returns generated values as Strings:

``` java linenums="1"
class Foo {
    String dateString;
    String enumString;
}

Instancio.of(Foo.class)
    .generate(field("dateString"), gen -> gen.temporal().localDate().past().asString())
    .generate(field("enumString"), gen -> gen.enumOf(MyEnum.class).as(e -> e.name().toUpperCase()))
    .create();
```

### Using `set()`

The `set()` method can be used for setting a static value to selected targets,
just like a regular setter method:

``` java linenums="1"
Person person = Instancio.of(Person.class)
    .set(field(Phone::getCountryCode), "+1")
    .set(all(LocalDateTime.class), LocalDateTime.now())
    .create();
```

However, unlike a regular set method that can only be invoked on a single object,
the above will set `countryCode` to "+1" on _all_ generated instances of `Phone` class.
Assuming the `Person` class contains a `List<Phone>`, they will all have the specified country code.
Similarly, all `LocalDateTime` values will be set to the same instance of `now()`.


### Using `supply()`

The `supply()` method has two variants:

``` java linenums="1"
supply(TargetSelector selector, Supplier<V> supplier)
supply(TargetSelector selector, Generator<V> generator)
```

The first accepts a `java.util.function.Supplier` and is for supplying *non-random* values.
The second accepts an Instancio {{Generator}} (a functional interface) and can be used for supplying *random* values.

#### Using supply() to provide *non-random* values

The following is another example of setting all `LocalDateTime` instances to `now()`.

``` java linenums="1"
Person person = Instancio.of(Person.class)
    .supply(all(LocalDateTime.class), () -> LocalDateTime.now())
    .create();
```

Unlike the earlier example using `set()`, this will assign a new instance for each `LocalDateTime`:

``` java linenums="1"
set(all(LocalDateTime.class), LocalDateTime.now())        // reuse the same instance for all dates
supply(all(LocalDatime.class), () -> LocalDateTime.now()) // create a new instance for each date
```

#### Using supply() to provide *random* values

The second variant of the `supply()` method can be used for supplying random values and objects.
This method takes a {{Generator}} as an argument, which is a functional interface with the following signature:

``` java linenums="1"
import org.instancio.Random;

interface Generator<T> {
    T generate(Random random);
}
```

Using the provided {{Random}} instance ensures that generated objects are reproducible.
Since `Generator` is a functional interface it can be specified as a lambda expression:

``` java linenums="1"
Person person = Instancio.of(Person.class)
        .supply(all(Phone.class), random -> Phone.builder()
                .countryCode(random.oneOf("+1", "+52"))
                .number(random.digits(7))
                .build())
        .create();
```

Generators can be used for generating simple value types as well as building complex objects.
They are described in more detail in the [Custom Generators](#custom-generators) section.

---

#### Summary of methods for customising objects


**Methods** `set(TargetSelector, Object)` and `supply(TargetSelector, Supplier)` are for supplying objects *as is*.
The provided objects are treated as read-only by the engine.
The behaviour of these methods cannot be customised.

- matching selectors will not be applied
- the engine will not modify or populate any fields of the supplied object
- callbacks are *not* invoked on objects provided by these methods

**Method** `supply(TargetSelector, Generator)` is for creating objects using custom `Generator` implementations.
This method offers configurable behaviour via the `AfterGenerate` hint.
By default, the hint is set to `POPULATE_NULLS_AND_DEFAULT_PRIMITIVES`, which implies:

- matching selectors will be applied
- the engine will populate `null` fields and primitive fields containing default values

The default value of the `AfterGenerate` hint can be overridden using `instancio.properties` and {{Settings}}.

!!! info
    Callbacks are always invoked on objects created by generators regardless of `AfterGenerate` value.

**Method** `generate(TargetSelector, GeneratorSpecProvider)` is for customising objects created by internal generators.
Such objects include value types (numbers, strings, dates) and data structures (collections, arrays).

- matching selectors are **always** applied
- matching callbacks are **always** invoked

By default, the engine generates non-null values, unless specified otherwise.


### Using `assign()`

The assignment API allows customising an object by passing in one or more `Assignment` objects as a vararg:

```java
InstancioApi<T> assign(Assignment... assignments);
```

Assignments can be created using static methods provided by the {{Assign}} class.
It provides three entry-point methods for creating an assignment:

```java linenums="1"
Assign.given(TargetSelector origin)
Assign.given(TargetSelector origin, TargetSelector destination)
Assign.valueOf(TargetSelector target)
```

Each `Assignment` may have:

- an origin selector - the source of the assignment; must match exactly one value
- destination selector(s) whose target(s) will be assigned a given value
- `Generator` for generating the value to assign
- `Predicate` that must be satisfied by the origin for the assignment to be applied
- `Function` for mapping the value before assigning to destination targets

The three types of expressions can be used for different use-cases described
in the following sections.

#### `Assign.valueOf(target)`

This builder provides two options:

- Assign value directly **to** the `target`
- Assign value **of** the `target` to another selector

The first option is to assign a value directly to the `target` selector using
`set()`, `supply()`, or `generate()` methods as shown in the following example:

```java
Assignment[] assignments = {
    Assign.valueOf(Person::getName).set("Bob"),
    Assign.valueOf(Person::getAge).generate(gen->gen.ints().range(1,100))
};

Person person = Instancio.of(Person.class)
    .assign(assignments)
    .create();
```

The second option is to set the value of the `target` to another selector.
For example, the following snippet assigns the value of `Person.firstName` to `Person.preferredName`:

```java linenums="1"
Assignment preferredName = Assign.valueOf(Person::getFirstName).to(Person::getPreferredName);

Person person = Instancio.of(Person.class)
    .assign(preferredName)
    .create();
```

This method supports an optional predicate to specify when the assignment should be applied.
In the following example, the preferred name is set to the first name only if the first name starts with "A".
Otherwise, the preferred name will be set to a random value.

```java linenums="1"
Person person = Instancio.of(Person.class)
    .generate(field(Person::getFirstName), gen -> gen.oneOf("Alice", "Alex", "Robert"))
    .assign(valueOf(Person::getFirstName)
            .to(Person::getPreferredName)
            .when((String firstName) -> firstName.startsWith("A")))
    .create()
```

In addition, the expression allows specifying a `Function` for transforming the result.
For example, the following snippet sets the preferred name to the same value as the first name,
unless the first name is *Robert*, in which case the preferred name will be set to *Bob*:

```java linenums="1"
Person person = Instancio.of(Person.class)
    .generate(field(Person::getFirstName), gen -> gen.oneOf("Alice", "Alex", "Robert"))
    .assign(valueOf(Person::getFirstName)
            .to(Person::getPreferredName)
            .as((String firstName) -> "Robert".equals(firstName) ? "Bob" : firstName))
    .create()
```

#### `Assign.given(origin)`

This expression allows setting different destination selectors with different values
based on a given origin and predicate. The following snippet sets
cancellation-related order data when the generated order status is `CANCELLED`:

```java linenums="1"
List<Order> orders = Instancio.ofList(Order.class)
    .assign(Assign.given(Order::getStatus)
        .is(OrderStatus.CANCELLED)
        .set(field(Order::getCancellationReason), "Shipping delays")
        .set(field(Order::isRefundIssued), true)
        .generate(field(Order::getCancellationDate), gen -> gen.temporal().instant().past()))
    .create();
```

#### `Assign.given(origin, destination)`

This expression allows mapping predicates to different values
for a given pair of origin and destination selectors:

```java linenums="1"
Person person = Instancio.of(Person.class)
    .assign(Assign.given(field(Address::getCountry), field(Phone::getCountryCode))
        .set(When.isIn("Canada", "USA"), "+1")
        .set(When.is("Italy"), "+39")
        .set(When.is("Poland"), "+48")
        .set(When.is("Germany"), "+49")
        .elseGenerate(gen -> gen.ints().range(1, 999).as(code -> "+" + code)))
    .create();
```

The {{When}} class provides convenience methods for creating predicates.
In addition to `set(predicate, value)` method shown above, this API
also supports `supply()` and `generate()`, as well as the following
optional methods to specify an `else` action if none of the predicates match:

- `elseSet()`
- `elseSupply()`
- `elseGenerate()`

#### Assignment Precedence

Assignments have higher precedence than `set()`, `supply()`, and `generate()`,
regardless of the selectors used. If the assignment's condition is not satisfied,
the value is generated as usual. In the following example, the city is set to
"Rome" if the country is "Italy", and to "foo" otherwise:

```java linenums="1"
List<Address> addresses = Instancio.ofList(Address.class)
    .generate(field(Address::getCountry), gen -> gen.oneOf("Italy", "Spain"))
    .set(field(Address::getCity), "foo")
    .assign(Assign.given(field(Address::getCountry)).is("Italy").set(field(Address::getCity), "Rome"))
    .create();
```

When the destination selectors of multiple assignments match the same target,
the [selector precedence](#selector-precedence) rules apply, regardless of the order
in which the assignments are specified. In the following example, the city will be set to "bar"
because the `field()` selector has higher precedence than the `fields()` selector:

```java linenums="1"
Address address = Instancio.of(Address.class)
    .assign(Assign.valueOf(field(Address::getCity)).set("bar"))
    .assign(Assign.valueOf(fields().named("city")).set("foo"))
    .create();
```

If the destination selectors have the same precedence, the last assignment wins.
If the condition of the winning assignment is not satisfied, the next matching assignment is evaluated.

#### Assignment Restrictions

##### Origin selector restrictions

When using assignments, the origin selector must match a single target.
For this reason, the origin does not support selector groups and
primitive/wrapper selectors, such as `allInts()`.

For example, `Assign.given(allStrings())` is acceptable for the following class
because there is only one string that matches the selector:

```java
record MyRecord(String string, Integer number) {}
```

but not for the following classes because `allStrings()` would match more than one string value:

```java
record MyRecord(String string1, String string2, Integer number) {}

record MyRecord(List<String> string, Integer number) {}
```

Convenience primitive/wrapper selectors, such as `allInts()`, are not accepted
by assignments as they are a shorthand for `Select.all(all(int.class). all(Integer.class))`.
Assignment expressions must specify either the primitive, or the wrapper type explicitly:
`Assign.given(all(Integer.class))`.


##### Collection restrictions

Assignments have an additional restriction when used with collections.
If the origin selector of an assignment targets a collection element,
then destination selector(s) must be within the collection.
Assuming we have the following data model:

```java
class Person {
    String name;
    String countryOfCitizenship;
    List<Address> addresses;
}

class Address {
    String street;
    String city;
    String country;
}
```

It is possible to create an assignment based on address `city` and fields `country`:

```java linenums="1"
Person person = Instancio.of(Person.class)
    .generate(field(Address::getCountry), gen -> gen.oneOf("France", "Italy", "Spain"))
    .assign(given(field(Address::getCountry), field(Address::getCity))
        .set(When.is("France"), "Paris")
        .set(When.is("Italy"), "Rome")
        .set(When.is("Spain"), "Madrid"))
    .create();
```

Since `Address` is a collection element, the assignment is scoped to each `Address` instance.
The following usage, on the other hand, is **invalid**:

```java linenums="1" title="Invalid usage"
Person person = Instancio.of(Person.class)
    .generate(field(Address::getCountry), gen -> gen.oneOf("France", "Italy", "Spain"))
    .assign(valueOf(Address::getCountry).to(Person::getCountryOfCitizenship))
    .create();
```

This is because `Address` is a collection element, therefore, `valueOf(Address::getCountry)` matches multiple values.
For this reason, no guarantee is made as to the value that will be assigned to `Person.countryOfCitizenship` field.

### Using `onComplete()`

Another option for customising generated data is using the {{OnCompleteCallback}},
a functional interface with the following signature:

``` java linenums="1"
interface OnCompleteCallback<T> {
    void onComplete(T object);
}
```

The `OnCompleteCallback` is invoked *after* the generated object has been fully populated.
Callbacks can be triggered only for objects:

- created internally by the engine
- created by custom generators

Callbacks are *never* invoked on objects provided using:

  - `supply(TargetSelector, Supplier)`
  - `set(TargetSelector, Object)`

The following example demonstrates how an `Address` object can be modified using a callback.
If a `Person` has a `List<Address>`, the callback will be invoked for every
instance of the `Address` class that was generated.

``` java linenums="1" title="Example: modifying an object via a callback"
Person person = Instancio.of(Person.class)
    .onComplete(all(Address.class), (Address address) -> {
        address.setCity("Vancouver");
        address.setProvince("BC");
        address.setCountry("Canada");
    })
    .create();
```

If the object is mutable, callbacks allow modifying multiple fields at once.
However, callbacks cannot be used to modify immutable types.

Another property of callbacks is that they are only invoked on non-null objects.
In the following example, all address instances are nullable.
Therefore, a generated address instance may either be `null` or a fully-populated object.
However, if a `null` was generated, the callback will not be invoked.

``` java linenums="1" title="Callbacks are only called on non-null values"
Person person = Instancio.of(Person.class)
    .withNullable(all(Address.class))
    .onComplete(all(Address.class), (Address address) -> {
        // only-called if the generated address is not null
    })
    .create();
```

### Using `filter()`

!!! info "Experimental API `@since 4.6.0`"

This method can be used to filter generated values using a predicate.
If the predicate evaluates to `false` for a given value, Instancio will generate a new value.
The new value will also be tested against the predicate, and so on.

A simple example is to generate a list of even numbers:

```java title="Example: generate even numbers" linenums="1"
List<Integer> evenNumbers = Instancio.ofList(Integer.class)
    .filter(allInts(), (Integer i) -> i % 2 == 0)
    .create();
```

A more realistic use case is to ensure that certain fields of a generated
object have unique values. For instance, we may want to generate a list of `Person`
objects with unique string and numeric values. If the `Person` contains numeric IDs,
this will ensure that the generated ID values are distinct across all instances:

```java title="Example: generate an object with unique values" linenums="1" hl_lines="5"
Set<?> generatedValues = new HashSet<>();

List<Person> persons = Instancio.ofList(Person.class)
    .size(100)
    .filter(all(allInts(), allLongs(), allStrings()), generatedValues::add)
    .create();
```
!!! attention ""
    <lnum>5</lnum> Generate distinct ints, longs and strings by rejecting duplicates.<br/>

!!! info "This is how [`withUnique()`](#using-withunique) API is implemented."

It should be noted that using the `filter()` method can be inefficient if the probability
of generating a random value that would be rejected by the predicate is high.
This is because a value that does not satisfy the predicate must be generated again.
This results in many values being generated and discarded.

!!! warning "Maximum retries"
    An exception will be thrown if the number of retries to generate a value for a given node exceeds `1000`.

In addition. it is not recommended to use `filter()` with POJOs or collections. For example,
if `isActive()` returns `false` in the following snippet, the entire `User` object will be generated from scratch:

```java title="Not recommended!" linenums="1"
List<User> users = Instancio.ofList(User.class)
    .filter(all(User.class), (User user) -> user.isActive())
    .create();
```

Therefore, customising objects using other APIs, such as [`generate()`](#using-generate)
should be preferred over `filter()`, if possible.

### Using `withUnique()`

!!! info "Experimental API `@since 4.8.0`"

This method can be used to generate unique values for a given selector's targets.
Assuming the following class:

```java
record Data(int foo, int bar) {}
```

The snippet below will generate a list of `Data` instances with unique `foo` values:

```java linenums="1"
List<Data> results = Instancio.ofList(Data.class)
    .size(100)
    .withUnique(field(Data::foo))
    .create();
```

Note that the values will be unique across _all_ targets that match the selector.
For instance, the following usages:

- `withUnique(allInts())`
- `withUnique(all(field(Data::foo), field(Data::bar))`

would result in unique values for `foo` and `bar` with no overlap (i.e. `foo` and `bar` are disjoint).
To generate unique values per field (with potential overlap), the `withUnique()`method must be specified per field:

```java linenums="1" hl_lines="3 4"
List<Data> results = Instancio.ofList(Data.class)
    .size(100)
    .withUnique(field(Data::foo)) // e.g. { 601, 42, 573, ...}
    .withUnique(field(Data::bar)) // e.g. { 888, 251, 42, ...}
    .create();
```
!!! attention ""
    <lnum>3-4</lnum> Note that the value `42` was generated for both fields.<br/>

If it is impossible to generate a sufficient number of  unique values after a certain number of attempts,
an exception will be thrown:

```java linenums="1" hl_lines="2 3"
List<Boolean> results = Instancio.ofList(Boolean.class)
    .size(10)
    .withUnique(allBooleans())
    .create();
```
!!! attention ""
    <lnum>2-3</lnum> Will fail as it's impossible to generate 10 unique booleans.<br/>

### Using `setBlank()`

!!! info "Experimental API `@since 4.7.0`"

This method can be used to initialise certain parts of an object to be blank using selectors.
Its behaviour is the same as the methods below (which can be used for creating a blank **root object**):

- `Instancio.createBlank(Class<T>)`
- `Instancio.ofBlank(Class<T>)`

Blank objects have the following properties:

- value fields (such as strings, numbers, dates) are `null`
- arrays, collections, and maps are empty
- references to POJOs are initialised to blank objects

For example, assuming the `Person` class below (getters and setters omitted):

```java linenums="1"
class Person {
    String name;
    LocalDate dateOfBirth;
    List<Phone> phoneNumbers;
    Address address;
}
```

The following snippet

```java linenums="1" hl_lines="1"
Person person = Instancio.of(Person.class)
    .setBlank(field(Person::getPhoneNumbers))
    .setBlank(all(Address.class))
    .create();
```
!!! attention ""
    <lnum>1</lnum> We use `of(Person.class)` and **not** `ofBlank(Person.class)`, as the latter would create a blank root object.<br/>

will produce a partially blank object, where only the `name` and `dateOfBirth` fields are populated with random values.
The `address` field has been set to a blank object and `phoneNumbers` to an empty `List`:

```
// Person[
//   name=NOBXGV,
//   dateOfBirth=2022-03-18,
//   phoneNumbers=[]
//   address=Address[street=null, city=null, country=null]
// ]
```

Blank objects can be customised further if needed. For example, we can set the country field to "Canada",
generate a collection of blank phones of size `2`, and set the `countryCode` to `+1` as shown below:

```java linenums="1"
Person person = Instancio.of(Person.class)
    .setBlank(field(Person::getPhoneNumbers))
    .setBlank(all(Address.class))
    .generate(field(Person::getPhoneNumbers), gen -> gen.collection().size(2))
    .set(field(Phone::getCountryCode), "+1")
    .set(field(Address::getCountry), "Canada")
    .create();

// Sample output:
// Person[
//   name=GLTJXQM,
//   dateOfBirth=2029-04-06,
//   phoneNumbers=[
//       Phone[countryCode=+1,number=<null>],
//       Phone[countryCode=+1,number=<null>]]
//   address=Address[street=null, city=null, country=Canada]
// ]
```

### Using `ignore()`

By default, Instancio will attempt to populate every non-static field value.
The `ignore` method can be used where this is not desirable:

``` java linenums="1" title="Example: ignoring certain fields and classes"
Person person = Instancio.of(Person.class)
    .ignore(field(Person::getPets))
    .ignore(all(LocalDateTime.class))
    .create();

// Or combining the selectors
Person person = Instancio.of(Person.class)
    .ignore(all(
        field(Person::getPets),
        all(LocalDateTime.class)))
    .create();
```

#### Precedence of `ignore()`

The `ignore()` method has higher precedence than other methods. For example, in the following snippet
specifying `ignore(all(LocalDateTime.class))` but supplying a value for the `lastModified` field
will actually generate a `lastModified` with a `null` value.


``` java linenums="1" title="Example"
Person person = Instancio.of(Person.class)
    .ignore(all(LocalDateTime.class))
    .supply(field(Person::getLastModified), () -> LocalDateTime.now())
    .create();
```

#### Usage of `ignore()` with Java records

When `ignore()` is used to target one of the required arguments of a `record` constructor,
then a default value for the ignored type will be generated.

``` java linenums="1" title="Example"
record PersonRecord(String name, int age) {}

PersonRecord person = Instancio.of(PersonRecord.class)
    .ignore(allInts())
    .ignore(allStrings())
    .create();

// will produce: PersonRecord[name=null, age=0]
```

### Nullable Values

By default, Instancio generates non-null values.
There are cases where this behaviour may need to be relaxed, for example,
to verify that a piece of code does not fail in the presence of certain `null` values.
There are a few ways to specify that values can be nullable which can broadly be grouped into two categories:

- field nullability
- array/collection element and map key/value nullability

#### Field nullability

Field declarations can be made nullable using:

- {{withNullable}} method of the builder API
- generator spec `nullable()` method (for generators that support it)
- {{Settings}}

For example, the following marks `Person.address` and all `String` fields as nullable:

``` java linenums="1"
Person person = Instancio.of(Person.class)
    .withNullable(field(Person::getAddress))
    .withNullable(allStrings())
    .create();
```

{{withNullable}} also applies to fields whose values are specified using `set()`, `supply()`, or `generate()`.

Some built-in generators also support marking values as nullable using the `nullable()` method.
As in the previous example, this also applies only to string fields,
and not, for example, `List<String>`:

```java linenums="1"
Person person = Instancio.of(Person.class)
    .generate(allStrings(), gen -> gen.string().nullable())
    .create();
```

The final example, using `Settings`, follows the same principle:

```java linenums="1"
Settings settings = Settings.create()
    .set(Keys.STRING_NULLABLE, true);

Person person = Instancio.of(Person.class)
    .withSettings(settings)
    .create();
```

#### Element nullability

Data structure elements can be made nullable using:

- array generator: `nullableElements()`
- collection generator: `nullableElements()`
- map generator: `nullableKeys()`, `nullableValues()`
- {{Settings}} keys
    - `Keys.ARRAY_ELEMENTS_NULLABLE`
    - `Keys.COLLECTION_ELEMENTS_NULLABLE`
    - `Keys.MAP_KEYS_NULLABLE`
    - `Keys.MAP_VALUES_NULLABLE`


``` java linenums="1" title="Example: specifying nullability using the collection generator" hl_lines="3 4"
Person person = Instancio.of(Person.class)
    .generate(field("phoneNumbers"), gen -> gen.collection()
            .nullable()
            .nullableElements())
    .create();
```
!!! attention ""
    <lnum>3</lnum> The collection itself is nullable.<br/>
    <lnum>4</lnum> Collection elements are nullable.

Assuming the `Person` class contains a `Map`, nullability can be specified for keys and values:

``` java linenums="1" title="Example: specifying nullability using the map generator"
Person person = Instancio.of(Person.class)
    .generate(all(Map.class), gen -> gen.map().nullableKeys().nullableValues())
    .create();
```

Lastly, element nullability can be specified using {{Settings}} as follows:

``` java linenums="1" title="Example: specifying nullability using Settings"
Settings settings = Settings.create()
    .set(Keys.COLLECTION_ELEMENTS_NULLABLE, true);

Person person = Instancio.of(Person.class)
    .withSettings(settings)
    .create();
```

## Subtype Mapping

Subtype mapping allows mapping a type to its subtype. This can be used for:

- specifying an implementation class for an abstract class or interface
- testing behaviour using different implementations

By default, Instancio does not resolve implementation classes of an abstract type.
The only exceptions to this are:

- JDK classes, such `List`, `Map`, `CharSequence`, etc.
  (which default to `ArrayList`, `HashMap`, and `String`, respectively).
- `sealed` interfaces and abstract classes (which default to a random implementation).

For user-defined abstract types, the implementation class must be specified via the API.
If not specified:

- a `null` value will be generated where the abstract type is a field
- an empty collection will be generated if the abstract type is a collection element
- an exception will be thrown if the root type is abstract and no subtype is specified

### Specifying Subtypes

The mapping can be specified using the `subtype()` method provided by {{InstancioApi}}:

``` java
subtype(TargetSelector selector, Class<?> subtype)
```

or the `mapType()` method declared by the {{Settings}} class:

``` java
mapType(Class<?> type, Class<?> subtype)
```

Functionally, the two methods are equivalent. However, one may be preferable over another
depending on the use case.

The `subtype()` method

- has higher precedence than the one offered by `Settings`
- provides more flexibility as it can be applied to any selector target, such as fields

The `Settings.mapType()` method, on the other hand

- can only be mapped based on class
- is reusable since an instance of `Settings` can be shared across multiple test methods
- allows subtypes to be specified via `instancio.properties` and applied automatically

The following is an example of using the `subtype()` method:

``` java linenums="1" hl_lines="2 4"
Person person = Instancio.of(Person.class)
    .subtype(all(all(Collection.class), all(Set.class)), TreeSet.class)
    .subtype(field(Person::getPet), Cat.class)
    .subtype(all(Address.class), AddressImpl.class)
    .create();
```
!!! attention ""
    <lnum>2</lnum> Group selector can be used as long as the subtype is valid for all group members.<br/>
    <lnum>4</lnum> Assuming `Address` is the superclass of `AddressImpl`.

The same can be specified using `Settings`:

``` java linenums="1" hl_lines="2"
Settings settings = Settings.create()
    .mapType(Pet.class, Cat.class)
    .mapType(Collection.class, TreeSet.class)
    .mapType(Set.class, TreeSet.class)
    .mapType(Address.class, AddressImpl.class);

Person person = Instancio.of(Person.class)
    .withSettings(settings)
    .create();
```
!!! attention ""
    <lnum>2</lnum> Note that this is not exactly equivalent to `subtype(field(Person::getPet), Cat.class)`,
    since the field selector is a more specific target.

Finally, when specifying the mapping via `instancio.properties`:

``` properties linenums="1"
subtype.java.util.Collection=java.util.TreeSet
subtype.java.util.Set=java.util.TreeSet
subtype.com.example.Pet=com.example.Cat
subtype.com.example.Address=com.example.AddressImpl
```

subtypes are resolved automatically:

``` java linenums="1"
Person person = Instancio.create(Person.class);

assertThat(person.getPet()).isExactlyInstanceOf(Cat.class)
```

In addition to specifying subtypes using the API or properties file, subtypes can be resolved
automatically by implementing the [`InstancioServiceProvider`](#instancio-service-provider-interface) interface.

## Using Models

A {{Model}} is a template for creating objects.
It encapsulates all the parameters specified using the builder API.
Once a model is defined, it can be used to create objects without duplicating the common properties.

``` java linenums="1" title="Example: creating objects from a Model" hl_lines="1 6"
Model<Person> simpsonsModel = Instancio.of(Person.class)
    .ignore(field(Person::getId))
    .set(field(Person::getLastName), "Simpson")
    .set(field(Address::getCity), "Springfield")
    .generate(field(Person::getAge), gen -> gen.ints().range(40, 50))
    .toModel();

Person homer = Instancio.of(simpsonsModel)
    .set(field(Person::getFirstName), "Homer")
    .create();

Person marge = Instancio.of(simpsonsModel)
    .set(field(Person::getFirstName), "Marge")
    .create();
```
!!! attention ""
    <lnum>1</lnum> The `Model` class itself does not expose any public methods, and its instances are effectively immutable.

!!! info "Objects created from a model inherit all the model's properties, including {{Settings}} and {{Mode}}."

!!! attention "A seed specified using the {{withSeed}} method is **not** inherited from a model. The seed applies only to the builder chain on which {{withSeed}} was called."

A model can also be used as a template for creating other models.
Using the previous example, we can define a new model with additional data:

``` java linenums="1"
Model<Person> simpsonsModelWithPets = Instancio.of(simpsonsModel)
    .supply(field(Person::getPets), () -> List.of(
                new Pet(PetType.CAT, "Snowball"),
                new Pet(PetType.DOG, "Santa's Little Helper"))
    .toModel();
```

Having a common model allows test methods to create custom objects by overriding the model's properties via selectors
(including properties of nested objects). This also works for immutable objects, such as Java records.

``` java linenums="1"
Person withNewAddress = Instancio.of(simpsonsModel)
    .set(field(Address:getCity), "Springograd")
    .create();
```

This approach reduces duplication and simplifies data setup, especially for complex classes with many fields and relationships.
More details on the benefits of using models, including a sample project, are provided in the article
[Creating object templates using Models](articles/creating-object-templates-using-models.md).

### Using `setModel()`

!!! info "Experimental API `@since 4.4.0`"

The method `setModel(TargetSelector, Model)` allows applying a model to another object using a selector.

To illustrate with an example, we will assume the following classes:

```java
record Foo(String value) {}
record Container(Foo fooA, Foo fooB) {}
```

Given a model of `Foo`:

```java linenums="1"
Model<Foo> fooModel = Instancio.of(Foo.class)
    .set(field(Foo::value), "foo")
    .toModel();
```

The model can be applied to a specific `Foo` field declared by the `Container`:

```java linenums="1"
Container container = Instancio.of(Container.class)
    .setModel(field(Container::fooA), fooModel)
    .create();

// Sample output: Container[fooA=Foo[value="foo"], fooB=Foo[value="ANBQNR"]]
```

`setModel()` works by applying selectors defined within the model to the target object.
In doing so, it narrows down the scope of selectors defined in the model, such as `field(Foo::value)`,
to the model's target `field(Container::fooA)`, as shown in this diagram:

<img src="/assets/setmodel-selector-scope.svg" alt="Selector scope applied by setModel()">

In other words, the `Container` creation example is equivalent to:

```java linenums="1" hl_lines="2"
Container container = Instancio.of(Container.class)
    .set(field(Foo::value).within(scope(Container::fooA)), "foo")
    .create();
```

`setModel()` works for all Instancio API methods that accept `TargetSelector` as an argument,
such as `assign()`, `generate()`, `ignore()`, and so on. However, the following properties of the `Model`
are **not** applied to the target object:

- `Settings`
- `lenient()` mode
- custom seed value, if any

#### Overriding Selectors Defined by the `Model`

When creating an object, it is possible to override selectors defined within the model.
Building on the previous example, we can override `field(Foo::value)` as follows:

```java linenums="1" hl_lines="3"
Container container = Instancio.of(Container.class)
    .setModel(field(Container::fooA), fooModel)
    .set(field(Foo::value).within(scope(Container::fooA)), "bar")
    .create();

// Sample output: Container[fooA=Foo[value="bar"], fooB=Foo[value="ORVQFJF"]]
```
!!! attention ""
    <lnum>3</lnum> This selector replaces the original selector defined by the `Model`.<br/>

In this example, the overriding selector is the same as the model's selector (including the scope).
If instead of:

```java
.set(field(Foo::value).within(scope(Container::fooA)), "bar")
```

we specify:

```java
.set(field(Foo::value), "bar")
```

Then the output will be:

```
Container[fooA=Foo[value="bar"], fooB=Foo[value="bar"]]
```

In addition, the original selector defined within the model will trigger an [unused selector](#selector-strictness) error.
In such cases, the model's selector can be marked as `lenient()`:

```java linenums="1" hl_lines="2"
Model<Foo> fooModel = Instancio.of(Foo.class)
    .set(field(Foo::value).lenient(), "foo")
    .toModel();
```

The reason for the error is that there are now two different selectors that match the same node `Foo.value`.
This can be verified by calling `verbose()`, which will output all the selectors and matching nodes:

```java linenums="1" hl_lines="4"
Container container = Instancio.of(Container.class)
    .setModel(field(Container::fooA), fooModel)
    .set(field(Foo::value).within(scope(Container::fooA)), "bar")
    .verbose()
    .create();
```

Will output:

```hl_lines="4 7"
Selectors and matching nodes, if any:

 -> Method: generate(), set(), or supply()
    - field(Foo, "value")
       \_ Node[Foo.value, depth=2, type=String]

    - field(Foo, "value").within(scope(Container, "fooA")).lenient()
       \_ Node[Foo.value, depth=2, type=String]

```

The output confirms that there are two different selectors matching the node `Foo.value`,
therefore selector with the lowest precedence will the trigger unused selector error unless it is marked as `lenient()`.

In summary, when a `Model` is provided to the `setModel()` method, the selectors defined
within the model will be subject to the usual [selector precedence rules](#selector-precedence).

## Custom Generators

Every type of object Instancio generates is through an implementation of the `Generator` interface.
A number of internal generators are included out of the box for creating strings, numeric types, dates, collections, and so on.
Custom generators can also be defined to satisfy certain use cases:

- Generating types not supported out of the box, for example from third-party libraries such as Guava.

- Creating pre-initialised domain objects. Some domain objects require to be constructed in a certain state to be valid.
To avoid duplicating the construction logic across different tests, it can be encapsulated by a custom generator that can be reused across the project.

- Distributing generators as a library that can be shared across projects.


The `Generator` is a functional interface with a single abstract method `generate(Random)`:


```java linenums="1"
@FunctionalInterface
interface Generator<T> {

    T generate(Random random);

    default Hints hints() {
        return null;
    }
}
```

If a generator produces random data, it must use the provided {{Random}} instance to guarantee that the created object can be reproduced for a given seed value.
The `hints()` method is for passing additional instructions to the engine. The most important hint is the {{AfterGenerate}} action which determines whether the engine should:

- populate uninitialised fields
- modify the object by applying matching selectors (if any)

```java linenums="1" title="An example of specifying hints"
@Override
public Hints hints() {
    return Hints.afterGenerate(AfterGenerate.APPLY_SELECTORS);
}
```

In short, the `AfterGenerate` enum defines what should happen to an object returned by a generator.
The exact semantics of `AfterGenerate` actions vary depending on the type of object.
Different rules are applied to POJOs, arrays, collections, and records.
For example, if a generator returns an instance of a `record`, the returned instance
cannot be modified regardless of the `AfterGenerate` hint.

The following describes the actions as they apply to POJOs:

- **`DO_NOT_MODIFY`**
  
    Indicates that the object created by the generator should not be modified.
    The engine will treat the object as read-only and assign it to the target field as is.
    Matching selectors will not be applied.

- **`APPLY_SELECTORS`**

    Indicates that the object can only be modified via matching selectors
    using `set()`, `supply()`, and `generate()` methods.

- **`POPULATE_NULLS`**

    Indicates that `null` fields declared by the object should be populated.
    In addition, the object will be modifiable using selectors as described
    by above by `APPLY_SELECTORS`.

- **`POPULATE_NULLS_AND_DEFAULT_PRIMITIVES`** **(default behaviour)**

    Indicates that primitive fields with default values declared by the object
    should be populated. In addition, the behaviour described by `POPULATE_NULLS`
    applies as well. Default primitives are defined as:

    - `0` for all numeric types
    - `false` for `boolean`
    - `'\u0000'` for `char`

- **`POPULATE_ALL`**

    Indicates that all fields should be populated, regardless of their initial values.
    This action will cause all the values to be overwritten with random data.
    This is the default mode the engine operates in when using internal generators.

When defining custom array or collection generators, the following hints can also be used:

- {{ArrayHint}}
- {{CollectionHint}}
- {{MapHint}}

#### Custom Generator Example

To illustrate the above with an example, consider the following generator that creates an instance of a `Phone`:

```java linenums="1"
class PhoneGenerator implements Generator<Phone> {

    @Override
    public Phone generate(Random random) {
        int countryCodeLength = random.intRange(1, 3);

        return Phone.builder()
            .countryCode("+" + random.digits(countryCodeLength))
            .number(random.digits(8))
            .build();
    }
}
```

Since no `hints()` are specified, the default `AfterGenerate` action is `POPULATE_NULLS_AND_DEFAULT_PRIMITIVES`.
Therefore, the generated object can be customised using selectors:

```java linenums="1"
Phone phone = Instancio.of(Phone.class)
    .set(field(Phone::getCountryCode), "+55")
    .create();
```

This will produce an object like `Phone[countryCode="+55", number="83703291"]`, where the `number`
is set by the `PhoneGenerator`, and the `countryCode` is overridden by applying the selector.
For certain use cases, it may be necessary to prevent deliberate or accidental modification
of generated objects. In such cases, the generator can include the `DO_NOT_MODIFY` hint as shown below:

```java linenums="1"
class PhoneGenerator implements Generator<Phone> {

    @Override
    public Phone generate(Random random) { /* same as before */ }

    @Override
    public Hints hints() {
        return Hints.afterGenerate(AfterGenerate.DO_NOT_MODIFY);
    }
}
```

In summary, a generator can instantiate an object and instruct the engine
what should be done with the object after `generate()` method returns using
the `AfterGenerate` hint.


!!! warning "Generating `record` objects"
    It should be noted that if a generator returns an instance of a `record`, then the created object cannot
    be modified regardless of the `AfterGenerate` hint. This is due to immutability of records,
    since they cannot be modified after construction.


!!! info "Custom generators can also be specified using the [Instancio Service Provider Interface](#instancio-service-provider-interface)"

## Assignment Settings

Assignment settings control whether values are assigned directly to fields (default behaviour)
or via setter methods. There are a few setting {{Keys}} that control the behaviour.

| `Keys` constant             | Value type             | Default        | Description                                                   |
|-----------------------------|------------------------|----------------|---------------------------------------------------------------|
| `ASSIGNMENT_TYPE`           | `AssignmentType`       | `FIELD`        | Should values be assigned via fields or setters               |
| `SETTER_STYLE`              | `SetterStyle`          | `SET`          | Naming convention used for setters                            |
| `ON_SET_FIELD_ERROR`        | `OnSetFieldError`      | `IGNORE`       | What should happen if field assignment fails                  |
| `ON_SET_METHOD_ERROR`       | `OnSetMethodError`     | `ASSIGN_FIELD` | What should happen if method assignment fails                 |
| `ON_SET_METHOD_NOT_FOUND`   | `OnSetMethodNotFound`  | `ASSIGN_FIELD` | What should happen if a field does not have a matching setter |
| `ON_SET_METHOD_UNMATCHED`   | `OnSetMethodUnmatched` | `IGNORE`       | What should happen if a setter does not have a matching field |
| `SETTER_EXCLUDE_MODIFIER`   | `int`                  | `0` (none)     | Which setters should be ignored based on method modifiers     |
| `OVERWRITE_EXISTING_VALUES` | `boolean`              | `true`         | Should initialised fields be overwritten with random values   |

To enable assignment via methods, `Keys.ASSIGNMENT_TYPE` can be set to `AssignmentType.METHOD`.
This setting only applies to mutable fields because `final` fields cannot have setters.
For non-static `final` fields Instancio will fall back to `AssignmentType.FIELD`.

When method assignment is enabled, Instancio will attempt to resolve setter names from field names using `SETTER_STYLE` setting.
This key's value is the `SetterStyle` enum that supports three naming conventions:

- `SET` - standard setter prefix: `setFoo("value")`
- `WITH` - for example: `withFoo("value")`
- `PROPERTY` - no prefix: `foo("value")`

There might be cases where a setter does not match any field using the configured naming convention.
`ON_SET_METHOD_UNMATCHED` determines what happens in such cases.
The default value is `OnSetMethodUnmatched.IGNORE`, therefore unmatched setters will not be invoked.
The behaviour can be overridden by setting the value to `OnSetMethodUnmatched.INVOKE`.

!!! warning "Special care must be taken when enabling unmatched setters in the presence of [overloaded setters](#overloaded-unmatched-setters)."

`SETTER_EXCLUDE_MODIFIER` specifies whether setters with certain method modifiers should be ignored (by default, there are no exclusions).
For example, using this setting it is possible to instruct Instancio to ignore private and package-private setters.

The remaining `ON_SET_*` keys are used to control error-handling behaviour:

| Key                       | Possible causes                                                                                       |
|---------------------------|-------------------------------------------------------------------------------------------------------|
| `ON_SET_FIELD_ERROR`      | type mismatch, unmodifiable field, access exception                                                   |
| `ON_SET_METHOD_ERROR`     | type mismatch, an exception is thrown by setter (e.g. due to validation)                              |
| `ON_SET_METHOD_NOT_FOUND` | method does not exist, or the name does not conform to the naming convention defined by `SetterStyle` |

All of the above can be set to ignore errors or fail fast by raising an exception.
In addition, both `ON_SET_METHOD_*` settings can be configured to fall back to field assignment in case of an error.

!!! warning "Setting `Keys.ON_SET_FIELD_ERROR` to `OnSetFieldError.IGNORE`"
    An error caused by assigning an incompatible type is considered a user error and is never ignored.<br/><br/>
    For example, attempting to `set(allStrings(), 12345)` will always trigger an error
    regardless of the `ON_SET_FIELD_ERROR` setting.

The following snippet illustrates how to create an object populated via setters.
In this example, `SetterStyle.PROPERTY` is used since the `Phone` class has setters without the *set* prefix:

```java linenums="1" title="Populating via setters"
class Phone {
    private String areaCode;
    private String number;

    void areaCode(String areaCode) {
        this.areaCode = areaCode;
    }

    void number(String number) {
        this.number = number;
    }
}

Settings settings = Settings.create()
        .set(Keys.ASSIGNMENT_TYPE, AssignmentType.METHOD)
        .set(Keys.SETTER_STYLE, SetterStyle.PROPERTY)
        .set(Keys.ON_SET_METHOD_ERROR, OnSetMethodError.IGNORE);

Phone phone = Instancio.of(Phone.class)
        .withSettings(settings)
        .create();
```

{{Settings}} can be specified per object, as shown above, or globally using a properties file:

```properties
assignment.type=METHOD
setter.style=PROPERTY
on.set.method.error=IGNORE
```

See [Configuration](#configuration) for details.

### Instantiation via Constructor

By default, Instancio instantiates a class using its no-argument constructor
when one is available. The object is then populated via fields or setters
(based on `Keys.ASSIGNMENT_TYPE`), overwriting any values the constructor may
have set (see [Initialised Fields](#initialised-fields)).

If a class does **not** declare a no-argument constructor, Instancio looks for a
constructor whose parameters can all be matched to fields. When such a constructor
is used, generated values are passed as constructor arguments, and the fields
assigned by the constructor are **not** re-assigned afterwards; the remaining
fields are populated as usual.

The order in which these approaches are tried is controlled by
`Keys.INSTANTIATION_STRATEGIES`, described below.

| `Keys` constant           | Value type                | Default                             | Description                                           |
|---------------------------|---------------------------|-------------------------------------|-------------------------------------------------------|
| `INSTANTIATION_STRATEGIES`| `InstantiationStrategies` | `NO_ARGS,ALL_ARGS,BYPASS_CONSTRUCTOR` | Ordered strategies used to instantiate objects      |
| `ON_CONSTRUCTOR_ERROR`    | `OnConstructorError`      | `BYPASS_CONSTRUCTOR`                | What should happen if the constructor throws an error |

For example, given the following class:

```java linenums="1"
class Person {
    private final String firstName; // final, and assigned via constructor
    private String lastName;        // not final, but assigned via constructor
    private Integer age;            // not assigned via constructor

    Person(String firstName, String lastName) {
        this.firstName = firstName;
        this.lastName = lastName;
    }

    // getters and setters omitted
}
```

`Instancio.create(Person.class)` will generate values for `firstName` and `lastName`
and pass them to the constructor. Since both fields are assigned by the constructor,
they will not be re-assigned via reflection, even though `lastName` is not `final`.
The `age` field is not a constructor parameter, so it is populated as usual.

Selectors targeting fields that map to constructor parameters are applied
to the values passed to the constructor, so the API works the same way
regardless of how a class is instantiated:

```java linenums="1"
Person person = Instancio.of(Person.class)
    .set(field(Person::getFirstName), "Bonnie")
    .create();
```

Constructor resolution works as follows:

- Among the value-passing constructor candidates, the one with the most parameters is preferred
  (note that by default a no-argument constructor, if present, is used before any value-passing constructor).
- Each constructor parameter is matched to a field by name and compatible type:
  the parameter type may also be a supertype of the field type
  (for example, a `Collection` parameter that is defensively copied into a `Set` field),
  or, for a primitive field, its wrapper type or a supertype thereof.
  Parameter names are read from the class file's debug information
  (emitted by default by Maven and Gradle builds), or via reflection
  if the class was compiled with the `-parameters` option.
  If parameter names are unavailable, no parameters can be matched.
- A value-passing constructor is used only if **all** of its parameters
  can be matched to fields (the `ALL_ARGS` strategy). Otherwise, the class is instantiated
  without invoking a value-passing constructor and populated via fields or setters.
  A constructor with an unmatched parameter is never invoked, since the value generated
  for such a parameter could not be reached by a selector.

!!! info "Records are matched by position, using the canonical constructor, and therefore do not depend on parameter names being available."

Lombok-generated constructors are supported. Classes annotated with `@Value`,
`@AllArgsConstructor`, `@RequiredArgsConstructor`, or `@Builder` are instantiated
via constructor as described above, since Lombok-generated parameters take the names
of the fields they are assigned to. (`@Builder` generates an all-args constructor,
which is used directly; the generated builder itself is not invoked.)

Note that `@Data` implies `@RequiredArgsConstructor`, which only includes `final`
and `@NonNull` fields. For a typical `@Data` class, where no fields are `final`,
this is a no-argument constructor, which has no parameters to match. Such classes
are therefore populated via fields or setters, as before.

`INSTANTIATION_STRATEGIES` is an ordered list of strategies. Instancio applies
them in order, using the first that succeeds in producing an instance. A strategy
that is not listed is not used. The available strategies are:

- `ALL_ARGS` - instantiate via constructor, but only if **all** of the constructor's
  parameters can be matched to fields; generated values are passed as arguments
- `NO_ARGS` - instantiate via the no-argument constructor, regardless of its
  visibility; the object is populated afterwards via fields or setters
- `BYPASS_CONSTRUCTOR` - allocate an instance without invoking any constructor
  (where the JVM permits it); the object is populated afterwards via fields or setters

For example, the default `NO_ARGS,ALL_ARGS,BYPASS_CONSTRUCTOR` uses the no-argument
constructor when available, then a fully-matched constructor, then falls back to
allocating the object without a constructor. Listing `ALL_ARGS` before `NO_ARGS`
reverses the first two, so that a class declaring both constructors is created via
the fully-matched one. Omitting `ALL_ARGS` disables instantiation via a
value-passing constructor entirely.

The strategies can also be configured in `instancio.properties` as a comma-separated list:

```properties
instantiation.strategies=NO_ARGS,ALL_ARGS,BYPASS_CONSTRUCTOR
```

If a constructor that Instancio invokes throws an exception (for example, due to
validation logic that rejects the generated arguments), the behaviour is determined
by `ON_CONSTRUCTOR_ERROR`:

- `BYPASS_CONSTRUCTOR` (default) - bypass the failed constructor, allocating the object
  without invoking any constructor and populating it via fields or setters
- `FAIL` - propagate the error by throwing an exception

`BYPASS_CONSTRUCTOR` does **not** resume the strategy list at the next entry: no other
constructor is attempted. Since allocating an object without a constructor is
what the `BYPASS_CONSTRUCTOR` *strategy* does, `create()` returns `null` if that
strategy is not listed in `INSTANTIATION_STRATEGIES`. For example, with `ALL_ARGS,NO_ARGS`, a throwing all-args
constructor yields `null` rather than falling back to the no-argument
constructor; add `BYPASS_CONSTRUCTOR` to the list, or use `FAIL`, if that is
not the behaviour you want.

!!! info "Records"
    Records are always created via the canonical constructor,
    regardless of the `INSTANTIATION_STRATEGIES` setting.

### Unmatched Setters

When `Keys.ASSIGNMENT_TYPE` is set to `METHOD`, Instancio parses fields *and* setters declared by a class.
In addition, it attempts to match each field to the corresponding setter using its name and parameter type.
If a setter does not have a matching field, it is treated as *unmatched*.
This can be illustrated using the following `Person` class.

```java linenums="1"
class Person {
    private final Map<String, String> attributes = new HashMap<>();
    private String name;

    String getName() {
        return name;
    }

    void setName(String name) {
        this.name = name;
    }

    String getFavouriteFood() {
        return attributes.get("FAVOURITE_FOOD");
    }

    void setFavouriteFood(String favouriteFood) {
        attributes.put("FAVOURITE_FOOD", favouriteFood);
    }
}
```

The class has the `setName(String)` method that matches the `String name` field. In addition,
it has the `setFavouriteFood(String)` method. This setter is unmatched because it does not
have a corresponding `String favouriteFood` field.

| Field         | Setter                     |                  |
|---------------|----------------------------|------------------|
| `String name` | `setName(String)`          | Matched setter   |
| `-`           | `setFavouriteFood(String)` | Unmatched setter |


#### Using `OnSetMethodUnmatched.INVOKE`

In the first example, we will create an object with the following settings and `verbose()` mode enabled:

```java linenums="1" hl_lines="3-5"
Person person = Instancio.of(Person.class)
    .withSettings(Settings.create()
            .set(Keys.ASSIGNMENT_TYPE, AssignmentType.METHOD)
            .set(Keys.ON_SET_METHOD_NOT_FOUND, OnSetMethodNotFound.IGNORE)
            .set(Keys.ON_SET_METHOD_UNMATCHED, OnSetMethodUnmatched.INVOKE))
    .verbose()
    .create();
```
!!! attention ""
    <lnum>3</lnum> Assign values via setter methods instead of fields.<br/>
    <lnum>4</lnum> Ignore fields that do not have a setter.<br/>
    <lnum>5</lnum> Invoke unmatched setters.


`verbose()` mode prints the node hierarchy to standard out:

```
<0:Person>
 ├──<1:Person: Map<String, String> attributes>    // Field without a setter
 │   ├──<2:String>  // map key
 │   └──<2:String>  // map value
 ├──<1:Person: String name; setName(String)>      // Field with a setter
 └──<1:Person: setFavouriteFood(String)>          // Setter without a field (unmatched setter)
```

The following is a sample object generated by the snippet:

```
Person(name=OHARWES, attributes={FAVOURITE_FOOD=JRKB})
```

The `attributes` map was not populated with random entries because `ON_SET_METHOD_NOT_FOUND`
was set to `OnSetMethodNotFound.IGNORE`. However, since `ON_SET_METHOD_UNMATCHED` was set to `OnSetMethodUnmatched.INVOKE`,
Instancio invoked the `setFavouriteFood` method passing in a random value.
Therefore, the map contains a `FAVOURITE_FOOD` entry.

Next, we will set `ON_SET_METHOD_NOT_FOUND` to `OnSetMethodNotFound.ASSIGN_FIELD`, keeping everything else the same:

```java linenums="1" hl_lines="4"
Person person = Instancio.of(Person.class)
    .withSettings(Settings.create()
            .set(Keys.ASSIGNMENT_TYPE, AssignmentType.METHOD)
            .set(Keys.ON_SET_METHOD_NOT_FOUND, OnSetMethodNotFound.ASSIGN_FIELD)
            .set(Keys.ON_SET_METHOD_UNMATCHED, OnSetMethodUnmatched.INVOKE))
    .verbose()
    .create();
```

This time, a sample output might look as follows:

```
Person(name=EJH, attributes={YQJ=CDQVQVL, WTUHE=GWXZ, FAVOURITE_FOOD=XCF, TYLHQJ=GKDIH})
```

In the above example, Instancio generates a map with random values and assigns it directly
via the field since it does not have a setter.
`setFavouriteFood` is also invoked, which adds the `FAVOURITE_FOOD` entry to the map.

#### Using `OnSetMethodUnmatched.IGNORE`

In the next example, we modify the above snippet to set `ON_SET_METHOD_UNMATCHED` to `OnSetMethodUnmatched.IGNORE`:

```java linenums="1" hl_lines="5"
Person person = Instancio.of(Person.class)
    .withSettings(Settings.create()
            .set(Keys.ASSIGNMENT_TYPE, AssignmentType.METHOD)
            .set(Keys.ON_SET_METHOD_NOT_FOUND, OnSetMethodNotFound.IGNORE)
            .set(Keys.ON_SET_METHOD_UNMATCHED, OnSetMethodUnmatched.IGNORE))
    .verbose()
    .create();
```

Since unmatched setters are ignored, the node hierarchy does not have the `<1:Person: setFavouriteFood(String)>` node:

```
<0:Person>
 ├──<1:Person: Map<String, String> attributes>
 │   ├──<2:String>
 │   └──<2:String>
 └──<1:Person: String name; setName(String)>
```

The sample output contains an empty map since the unmatched setter was not invoked:

```
Person(name=NQMNABNBM, attributes={})
```

If we modify the last example to set `Keys.ON_SET_METHOD_NOT_FOUND` to `OnSetMethodNotFound.ASSIGN_FIELD`,
then the `attributes` map will be populated with random entries but no `FAVOURITE_FOOD`.


#### Overloaded unmatched setters

Special care must be taken when a field has more than one setter.
Consider the following class with two `setValue` methods:

```java linenums="1"
class Pojo {
    private int value;

    int getValue() {
        return value;
    }

    void setValue(int value) {
        System.out.println("setValue(int) called with: " + value);
        this.value = value;
    }

    void setValue(double value) {
        System.out.println("setValue(double) called with: " + value);
        this.value = (int) value;
    }
}
```

At first glance, the following example should produce the `value` field set to `123`:

```java linenums="1"
Pojo pojo = Instancio.of(Pojo.class)
    .withSettings(Settings.create()
            .set(Keys.ASSIGNMENT_TYPE, AssignmentType.METHOD)
            .set(Keys.ON_SET_METHOD_UNMATCHED, OnSetMethodUnmatched.INVOKE))
    .set(field(Pojo::getValue), 123)
    .verbose()
    .create();
```

However, running the snippet will produce the following output:

```
setValue(int) called with: 123
setValue(double) called with: 7387.1580772
```

This is because `ON_SET_METHOD_UNMATCHED` is set to `OnSetMethodUnmatched.INVOKE`,
which results in two nodes related to the `value` field:

```
<0:Pojo>
 ├──<1:Pojo: int value; setValue(int)>      // field with matching setter
 └──<1:Pojo: setValue(double)>              // unmatched setter without a field
```

Instancio would populate each of these nodes.
Nodes that have fields are populated first, and nodes without fields (unmatched setters) are last.
The reason for this is that unmatched setters often require fields to be initialised before being invoked
(for instance, an unmatched setter might be adding an element to a collection).

Therefore, for the above snippet to produce the expected value of `123`,
the `setValue(double)` method would need to be ignored (or `ON_SET_METHOD_UNMATCHED` set to `OnSetMethodUnmatched.IGNORE`):

```java linenums="1" hl_lines="6"
Pojo pojo = Instancio.of(Pojo.class)
    .withSettings(Settings.create()
            .set(Keys.ASSIGNMENT_TYPE, AssignmentType.METHOD)
            .set(Keys.ON_SET_METHOD_UNMATCHED, OnSetMethodUnmatched.INVOKE))
    .set(field(Pojo::getValue), 123)
    .ignore(setter(Pojo.class, "setValue", double.class))
    .create();
```
!!! attention ""
    <lnum>6</lnum> Because the method is overloaded, the selector `setter(Pojo.class, "setValue", double.class)`
    must be used to specify the parameter explicitly, instead of the more concise `setter(Pojo::setValue)`.

### Initialised Fields

The setting `Keys.OVERWRITE_EXISTING_VALUES` controls whether Instancio can overwrite initialised fields
with random values. "Initialised" is defined as having a non-default value. Default values are:

- `0` for `byte`, `short`, `int`, `long`, `float`, `double`, and `char`
- `false` for `boolean`
- `null` for `Object`

Below are a few examples of how this setting
works using the following class (getters and setters omitted):

```java linenums="1"
class Foo {
    String value = "initial";
}
```

By default, `OVERWRITE_EXISTING_VALUES` is set to `true`.
As a result, Instancio overwrites initialised fields with random values.

```java linenums="1" hl_lines="3" title="Default behaviour"
Foo foo = Instancio.create(Foo.class);

// Sample output: Foo[value=VEQHJ]
```

When `OVERWRITE_EXISTING_VALUES` is set to false `false`, the initialised value is preserved.

```java linenums="1" hl_lines="2 5" title="Preserve initialised values"
Foo foo = Instancio.of(Foo.class)
    .set(Keys.OVERWRITE_EXISTING_VALUES, false)
    .create();

// Output: Foo[value=initial]
```

Finally, regardless of the `OVERWRITE_EXISTING_VALUES` setting, initialised values can be overwritten using a selector.

```java linenums="1" hl_lines="3 6" title="Overwrite initialised value using a selector"
Foo foo = Instancio.of(Foo.class)
    .set(Keys.OVERWRITE_EXISTING_VALUES, false)
    .set(field(Foo::getValue), "Hello")
    .create();

// Output: Foo[value=Hello]
```

## Maximum Depth Setting

This setting controls the maximum depth for populating an object.
Instancio will populate values up to the maximum depth.
Beyond that, values will be `null` unless the maximum depth is set to a higher value.

The count starts from the root object, which is at depth 0.
Children of the root object are at depth 1, grandchildren at depth 2, and so on.
The default value is defined by the `Keys.MAX_DEPTH` setting key.

The primary reasons for modifying this setting are:

- **To improve the performance.**

    The performance may be inadequate when generating data for large complex classes.
    Consider reducing the maximum depth value in such cases
    (and also, using `ignore()` to exclude certain objects).

- **To generate data beyond the default maximum depth.**

    If the default maximum depth is not sufficient to fully populate an object,
    consider increasing the value.

### Modifying Maximum Depth

The setting can be set to a custom value using one of the following options,
from lowest to highest precedence.

Using `instancio.properties` to define a new global maximum depth:

```properties
max.depth=15
```

Using {{Settings}} with `Keys.MAX_DEPTH` key.

```java
Settings settings = Settings.create().set(Keys.MAX_DEPTH, 15);
Person person = Instancio.of(Person.class)
    .withSettings(settings)
    .create();
```

Using the API method {{withMaxDepth}}:

```java
Person person = Instancio.of(Person.class)
    .withMaxDepth(15)
    .create();
```

## Cyclic Objects

Data models often have circular relationships. A common example is a one-to-many relationship among JPA entities.
Consider the following example where each `OrderItem` references the `Order` to which it belongs
(getters and setters omitted for brevity):

```java linenums="1"
class Order {
    Long id;
    List<OrderItem> items;
}

class OrderItem {
    Long id;
    Order order;
}
```

The default behaviour of Instancio is to terminate cycles with a `null` reference.
For example, the following snippet will produce `OrderItem.order` references set to `null`:

```java linenums="1"
Order order = Instancio.create(Order.class);

// Sample output:
// Order(id=2132, items=[OrderItem(id=9318, order=null), OrderItem(id=6077, order=null)])
```

It is, however, possible to set a back-reference to the root object instead of generating `null`.
One way to accomplish this is using the [`assign()`](#using-assign) API:

```java linenums="1"
Order order = Instancio.of(Order.class)
    .assign(valueOf(root()).to(OrderItem::getOrder))
    .create();

assertThat(order.getItems()).allSatisfy(item ->
    assertThat(item.getOrder()).isSameAs(order));
```

An alternative option is to assign back-references automatically using the `Keys.SET_BACK_REFERENCES` setting.
The following snippet will produce the same result as the example above:

```java linenums="1" hl_lines="1 4"
Settings settings = Settings.create().set(Keys.SET_BACK_REFERENCES, true);

Order order = Instancio.of(Order.class)
    .withSettings(settings)
    .create();
```
!!! attention ""
    <lnum>1</lnum> Note that this setting must be enabled explicitly using `Settings` or `instancio.properties`


When this setting is enabled, Instancio will set the `OrderItem.order` reference to a previously generated
`Order` instance. In this example it happens to be the root object.

It should be noted that in certain cases, enabling `SET_BACK_REFERENCES` may produce unwanted results.
Consider the following example of creating an `OrderItem`:

```java linenums="1"
OrderItem item = Instancio.of(OrderItem.class)
    .withSettings(Settings.create().set(Keys.SET_BACK_REFERENCES, true))
    .create();
```

This will produce the following objects:

``` mermaid
graph LR
  A[OrderItem] --> B[Order];
  B --> C["List&lt;OrderItem&gt;"];
```

where **all** elements of `List<OrderItem>` are the **same instance** of the `OrderItem`.


# Cartesian Product

!!! info "Experimental API `@since 4.0.0`"

The following methods are the entry points for generating the Cartesian product:

``` java linenums="1" title="Cartesian Product API"
Instancio.ofCartesianProduct(Class<T> type)
Instancio.ofCartesianProduct(TypeTokenSupplier<T> supplier)
Instancio.ofCartesianProduct(Model<T> model)
```

Inputs can be specified using the following method:

```java
with(TargetSelector, Object...)
```

As an example, consider the snippet below.

```java linenums="1"
record Widget(String type, int num) {}

List<Widget> results = Instancio.ofCartesianProduct(Widget.class)
    .with(field(Widget::type), "FOO", "BAR", "BAZ")
    .with(field(Widget::num), 1, 2, 3)
    .create();
```

This will produce a list containing 9 results in lexicographical order:

```python
[Widget[type=FOO, num=1],
 Widget[type=FOO, num=2],
 Widget[type=FOO, num=3],
 Widget[type=BAR, num=1],
 Widget[type=BAR, num=2],
 Widget[type=BAR, num=3],
 Widget[type=BAZ, num=1],
 Widget[type=BAZ, num=2],
 Widget[type=BAZ, num=3]]
```

### Limitations

The selector passed to the `with()` method must match a single target.
For example, the target cannot be a collection element:

```java linenums="1"
record Widget(String type, int num) {}
record Container(List<Widget> widgets) {}

List<Container> results = Instancio.ofCartesianProduct(Container.class)
    .with(field(Widget::type), "FOO", "BAR", "BAZ")
    .with(field(Widget::num), 1, 2, 3)
    .create();
}
```

The above will produce an error with a message: `"no item is available to emit()"`.


# Bean Validation

Instancio can generate valid data based on Bean Validation annotations.
This is an experimental feature and is disabled by default.

The feature can be enabled via {{Settings}} using `Keys.BEAN_VALIDATION_ENABLED`,
or globally, using `instancio.properties`:

```properties
bean.validation.enabled=true
```

Instancio supports annotations from:

- `jakarta.validation.constraints`
- `org.hibernate.validator.constraints`

It will generate data based on the constraints, depending on what is available on the classpath.
Instancio does not provide the dependencies transitively.

=== "`jakarta.validation`"
    ```xml
    <dependency>
        <groupId>jakarta.validation</groupId>
        <artifactId>jakarta.validation-api</artifactId>
        <version>${jakarta-validation-api-version}</version>
    </dependency>
    ```
=== "`hibernate`"
    ```xml
    <dependency>
        <groupId>org.hibernate.validator</groupId>
        <artifactId>hibernate-validator</artifactId>
        <version>${hibernate-validator-version}</version>
    </dependency>
    ```

By default, Instancio reads annotations from fields. The behaviour can be customised to read annotations from
getters instead. This can be done using the `Keys.BEAN_VALIDATION_TARGET` setting or `instancio.properties`:

```properties
bean.validation.target=GETTER
```

## Annotations and Settings

When Bean Validation is enabled, constraint annotations take precedence over size and length settings,
such as `Keys.COLLECTION_MIN_SIZE`, `Keys.MAP_MIN_SIZE`, `Keys.ARRAY_MIN_SIZE`, and `Keys.STRING_MIN_LENGTH`.
The max settings (e.g. `Keys.COLLECTION_MAX_SIZE`) are only used to limit the size of generated values,
for example, when an annotation does not specify a max (`@Size(min = 1)` has a default max of `Integer.MAX_VALUE`).
Empty values are not generated unless the annotation requires it.

The following table shows the size of a generated collection for a few sample annotations and settings.
The same rules apply to maps, arrays, and strings, using their respective settings.

| Annotation                 | `COLLECTION_MIN_SIZE` | `COLLECTION_MAX_SIZE` | Generated<br>size | Notes                                                     |
|:---------------------------|:---------------------:|:---------------------:|:-----------------:|:----------------------------------------------------------|
| `@Size(min = 1, max = 25)` |          11           |          11           |       1..11       | min from annotation, max limited by setting               |
| `@Size(min = 1, max = 25)` |          50           |          50           |       1..25       | annotation range takes precedence                         |
| `@Size(min = 1)`           |           2           |           6           |       1..6        | max limited by setting                                    |
| `@Size`                    |           2           |           6           |       1..6        | empty collections are not generated by default            |
| `@Size(max = 4)`           |           2           |           6           |       1..4        | max from annotation                                       |
| `@Size(min = 5, max = 8)`  |          11           |          11           |       5..8        | annotation range takes precedence                         |
| `@Size(min = 2, max = 24)` |          11           |          11           |       2..3        | wide range: max is limited to `min` + 50%                 |
| `@Size(min = 8)`           |           2           |           3           |       8..12       | wide range: max is limited to `min` + 50%                 |
| `@Size(max = 0)`           |           2           |           6           |         0         | always empty                                              |
| `@NotEmpty`                |          11           |          11           |        11         | no size constraint specified, settings are used           |

To generate values of a specific size, use a generator spec, which takes precedence over annotations:

```java linenums="1"
Person person = Instancio.of(Person.class)
    .generate(all(List.class), gen -> gen.collection().size(11))
    .create();
```

## Supported Annotations

The list of supported annotations is provided below.
Anything not listed is unsupported, including `*.List` annotations.

### Jakarta

- `@AssertFalse`
- `@AssertTrue`
- `@DecimalMax`
- `@DecimalMin`
- `@Digits`
- `@Email`
- `@Future` (not supported by `MonthDay`)
- `@FutureOrPresent` (delegates to `Future`)
- `@Max`
- `@Min`
- `@Negative`
- `@NegativeOrZero`
- `@NotBlank` (delegates to `NotEmpty`)
- `@NotEmpty`
- `@NotNull`
- `@Past` (not supported by `MonthDay`)
- `@PastOrPresent` (delegates to `Past`)
- `@Positive`
- `@PositiveOrZero`
- `@Size`

### Hibernate

#### Standard

- `@CreditCardNumber`
- `@DurationMin`
- `@DurationMax`
- `@EAN`
- `@ISBN`
- `@Length`
- `@LuhnCheck` (`ignoreNonDigitCharacters` is ignored, only digits are generated)
- `@Mod10Check` (`ignoreNonDigitCharacters` is ignored, only digits are generated)
- `@Mod11Check` (`ignoreNonDigitCharacters` is ignored, only digits are generated)
- `@Range`
- `@UniqueElements`
- `@URL` (`protocol`, `host`, `port` are supported; `regexp` not supported)
- `@UUID`

#### Brazilian

- `@CNPJ`
- `@CPF`
- `@TituloEleitoral`

#### Polish

- `@NIP`
- `@PESEL`
- `@REGON`

#### Russian

- `@INN`

# JPA

In addition to [Bean Validation](#bean-validation), Instancio supports generating data
based on JPA `@Column` annotation. This is an experimental feature available from version `3.3.0`.
It is disabled by default and can be enabled via {{Settings}} using `Keys.JPA_ENABLED`,
or globally, using `instancio.properties`:

```properties
jpa.enabled=true
```

In addition, `jakarta` API must be present on the classpath for the feature to be activated.
Instancio does not provide the dependency transitively:

```xml
<dependency>
    <groupId>jakarta.persistence</groupId>
    <artifactId>jakarta.persistence-api</artifactId>
    <version>${jakarta-persistence-api-version}</version>
</dependency>
```

!!! warning
    If you are using Hibernate with [bytecode enhancement](https://docs.jboss.org/hibernate/stable/orm/userguide/html_single/Hibernate_User_Guide.html#BytecodeEnhancement)
    enabled, you may need to ignore fields with names starting with `$$_`.

## Supported Attributes

The following `@Column` attributes are supported:

- `precision` - supported by `Float`, `Double`, and `BigDecimal` fields (with limitations described below)
- `scale` - supported by `Float`, `Double`, and `BigDecimal` fields
- `length` - supported by `String` fields

#### Limitations

If used with `Keys.BEAN_VALIDATION_ENABLED`, Bean Validation annotations take precedence.
For instance, the `precision` attribute is not honoured if a field is annotated with any of the following
Bean Validation/Hibernate Validator annotations:

- `@Min`, `@Max`
- `@DecimalMin`, `@DecimalMax`
- `@Negative`, `@NegativeOrZero`
- `@Positive`, `@PositiveOrZero`
- `@Range`

To illustrate with an example, consider the following field declaration:

```java linenums="1"
@Column(precision = 5, scale = 3)
@Min(1)
@Max(7)
private BigDecimal value;
```

`precision = 5, scale = 3` implies a range of `[10.000, 99.999]`,
whereas the `@Min` and `@Max` limit the range to `[1, 7]`.
Since the `@Min` and `@Max` annotations take precedence, the `precision` attribute will be ignored,
and the generated `value` will be between `1.000` and `7.000`, inclusive, and have the specified scale of `3`.

# Data Feeds

!!! info "Experimental API `@since 5.0.0`"

Some tests are better expressed when test data is defined in an external resource.
This is especially true when tests require a large or complex dataset, making it impractical
to define the data within the test class. The {{ Feed }} interface has been added to simplify working
with data from external sources.

There are several methods for creating a feed, detailed in the following sections.
For demonstration purposes, we will use a `persons.csv` file located at the root
of the classpath (e.g., `src/test/resources/persons.csv`):

!!! info "The sample data is referenced in all subsequent examples."

```csv title="persons.csv (first three records, formatted for clarity)"
firstName, lastName, dateOfBirth, gender
John,      Doe,      2001-11-22,  MALE
Alice,     Smith,    1977-07-15,  FEMALE
Bob,       Brown,    1999-12-01,  MALE
```

and the `Person` class defined as:

```java linenums="1"
// Getters and setters omitted for brevity
class Person {
    Long id;
    String firstName;
    String lastName;
    LocalDate dateOfBirth;
    Gender gender;
}
```

## Using `applyFeed()`

The `applyFeed()` method allows creating a feed using the `FeedProvider` API
and mapping the feed data to a POJO or a `record` using a selector:

```java linenums="1"
applyFeed(TargetSelector, FeedProvider)
```

Here's an example that maps data from the `persons.csv` file to `Person` objects:

```java linenums="1"
List<Person> persons = Instancio.ofList(Person.class)
    .size(10)
    .applyFeed(all(Person.class), feed -> feed.ofResource("persons.csv"))
    .create();

// Output:
// [Person[id=1083, firstName="John", lastName="Doe", dateOfBirth=2001-11-22, gender=MALE],
//  Person[id=9485, firstName="Alice", lastName="Smith", dateOfBirth=1977-07-15, gender=FEMALE],
//  Person[id=3576, firstName="Bob", lastName="Brown", dateOfBirth=1999-12-01, gender=MALE],
//  ...snip...]
```

The mapping works as follows:

- Data properties are mapped to matching field names declared by the class.
- Class fields that do not have a corresponding property in the data file are populated
with random values (such as the `id` field in the previous example).
- If a data property does not map to any field in the target class, an exception will be thrown.
  To ignore unmatched properties, set the `Keys.ON_FEED_PROPERTY_UNMATCHED`
  setting to `OnFeedPropertyUnmatched.IGNORE`.

A feed can also be applied to elements of a specific collection or array using an
[element selector](#element-selectors), including a subset of elements
via an index spec:

```java linenums="1"
Customer customer = Instancio.of(Customer.class)
    .applyFeed(elementOf(Customer::orders).range(0, 1), feed -> feed.ofResource("orders.csv"))
    .create();
```

!!! attention ""
    <lnum>2</lnum> Applies the feed only to the first two orders;
    the remaining elements are populated with random values.<br/>

## Custom Feeds

Custom feeds can be created by extending the {{ Feed }} interface:

```java linenums="1"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {}
```

Defining a custom feed allows reusing it across multiple tests,
avoiding the need to hard-code the file name:

```java linenums="1" hl_lines="2"
List<Person> persons = Instancio.ofList(Person.class)
    .applyFeed(all(Person.class), feed -> feed.of(PersonFeed.class))
    .create();
```

In addition to passing the` PersonFeed` class to the `applyFeed()` method,
we can also instantiate an instance of the feed using the methods below.
The first method is a shorthand API, while the second is a builder that can be used
to customise an instance of a feed:


```java linenums="1"
Instancio.createFeed(Class<F> feedClass)
Instancio.ofFeed(Class<F> feedClass).create()
```

```java linenums="1" title="An example of creating a feed instance"
PersonFeed personFeed = Instancio.createFeed(PersonFeed.class);
```

While `PersonFeed` does not declare any methods, it inherits several convenience methods
from `Feed` for accessing specific data properties, such as the `lastName`.
For example, to create an instance of the `PersonFeed` and populate only the last names:

```java linenums="1" hl_lines="1 4"
PersonFeed personFeed = Instancio.createFeed(PersonFeed.class);

List<Person> persons = Instancio.ofList(Person.class)
    .generate(field(Person::getLastName), personFeed.stringSpec("lastName"))
    .create();
```

The `stringSpec()` method is an example of a "feed spec",
which will be described in more detail in the next section.

## Feed Specs

The `Feed` interface provides various methods for retrieving data.
These methods return a `FeedSpec<T>` and automatically convert values to the specified type `T`
(see [Default String Conversion](#default-string-conversion) for the list of supported types):

```java
FeedSpec<String> stringSpec(String propertyName);
FeedSpec<Boolean> booleanSpec(String propertyName);
FeedSpec<Integer> intSpec(String propertyName);
// ...
```

!!! note "From here on, we will refer to methods that return a `FeedSpec` as _feed specs_."

In addition to the built-in methods, Instancio supports defining custom feed specs.
By convention, method names automatically map to the corresponding properties in the data feed.

```java linenums="1"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {

    FeedSpec<String> lastName();

    FeedSpec<Integer> age();
}
```

By declaring an explicit method such as `lastName()`, we can avoid calling
`stringSpec("lastName")` with a hard-coded property name.

```java linenums="1" hl_lines="4"
PersonFeed personFeed = Instancio.createFeed(PersonFeed.class);

List<Person> persons = Instancio.ofList(Person.class)
    .generate(field(Person::getLastName), personFeed.lastName())
    .create();
```

To summarise, feed data can be accessed using:

- built-in feed spec methods: `stringSpec("lastName")`, `intSpec("age")`
- user-defined feed spec methods: `lastName()`, `age()`

### Using Feed Specs

The `FeedSpec` type supports a couple of different use cases.
Under the hood, the `FeedSpec` type is an implementation of a `Generator`.
Therefore, it can be passed to the `supply()` and `generate()` methods as demonstrated earlier.
Moreover, the `FeedSpec` interface extends {{ ValueSpec }}, which
provides methods such as `get()` and `list()` for generating values:

```java linenums="1"
PersonFeed personFeed = Instancio.createFeed(PersonFeed.class);

String firstName = personFeed.firstName().get(); // John

List<String> firstNamesList = personFeed.firstName().list(10); // [John, Alice, Bob, ...]

int yearOfBirth = personFeed.dateOfBirth().map(LocalDate::getYear);
```

!!! info "See [Creating Simple Values](#creating-simple-values) for a summary of `ValueSpec` methods."

In addition, feed spec methods support the following annotations:

- [`@AliasSpec`](#aliasspec)
- [`@TemplateSpec`](#templatespec)
- [`@GeneratedSpec`](#generatedspec)
- [`@FunctionSpec`](#functionspec)
- [`@WithStringMapper`](#withstringmapper)
- [`@WithPostProcessor`](#withpostprocessor)
- [`@NullableSpec`](#nullablespec)

### `@AliasSpec`

This annotation allows mapping a data property using the annotation attribute instead
of the spec method name. This decouples method names from specific data properties:

```java linenums="1" hl_lines="3"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {
    @AliasSpec("lastName")
    FeedSpec<String> surname();
}
```
!!! attention ""
    <lnum>3</lnum> Specifies that the `surname()` method corresponds to the `lastName` property in the data feed.

This approach removes the requirement for method names to match exact data property names.

### `@TemplateSpec`

The `@TemplateSpec` annotation enables the definition of spec methods using string templates with `${placeholders}`:

```java linenums="1" hl_lines="6"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {
    @AliasSpec("lastName")
    FeedSpec<String> surname();

    @TemplateSpec("Hello ${firstName} ${surname}")
    FeedSpec<String> greeting();
}
```

In the example above, placeholders like `${firstName}` and `${surname}` can directly map
to data properties or other feed spec method names.

When invoking the `greeting()` method with the `persons.csv` data defined earlier,
it produces the following output:

```java linenums="1"
PersonFeed personFeed = Instancio.createFeed(PersonFeed.class);

personFeed().greeting().get(); // Hello John Doe
personFeed().greeting().get(); // Hello Alice Smith
// snip...
```

### `@GeneratedSpec`

The `@GeneratedSpec` annotation allows defining feed specs that generate data not present
in the data file, but rather by using a specified generator.

Here's an example using `@GeneratedSpec` to generate random `lastModified` values that are in the past:

```java linenums="1" hl_lines="4"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {

    @GeneratedSpec(PastInstantGenerator.class)
    FeedSpec<Instant> lastModified();

    class PastInstantGenerator implements Generator<Instant> {
        @Override
        public Instant generate(Random random) {
            long nanosAgo = random.longRange(1, Long.MAX_VALUE);
            return Instant.now().minusNanos(nanosAgo);
        }
    }
}
```

In this example, the `lastModified()` method in `PersonFeed` uses `@GeneratedSpec`
to specify `PastInstantGenerator` as the generator for `Instant` values.
This approach allows for generation of data that complements existing data in the feed.

### `@FunctionSpec`

The `@FunctionSpec` annotation enables combining inputs from one or more data properties
or spec methods to produce a result using a specified `FunctionProvider`.
It has two attributes:

- `params` - specifies the names of data properties or spec methods used as inputs.
- `provider` - refers to a class implementing `FunctionProvider`, which processes inputs and returns a result.

For example, the following snippet generates a person's bio from
the `firstName`, `lastName`, and `dateOfBirth` properties:

```java linenums="1" hl_lines="4 9"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {

    @FunctionSpec(params = {"firstName", "lastName", "dateOfBirth"}, provider = BioProvider.class)
    FeedSpec<String> bio();

    class BioProvider implements FunctionProvider {

        String describePerson(String firstName, String lastName, LocalDate dateOfBirth) {
            int age = Period.between(dateOfBirth, LocalDate.now()).getYears();
            return String.format("%s %s is %d years old", firstName, lastName, age);
        }
    }
}
```

The `@FunctionSpec.provider` annotation attribute is a reference to a class implementing the `FunctionProvider`.
The `FunctionProvider` implementations must have exactly one method matching the `@FunctionSpec.params`.

Additionally, `org.instancio.Random` can be declared as the last parameter if randomisation is required.
For instance, the method declared by `BioProvider` can also be defined as:

```java linenums="1"
String describePerson(String firstName, String lastName, LocalDate dateOfBirth, Random random) {
    // ...
}
```

where the `random` instance can be used to randomise the output (if necessary) with the usual
reproducibility guarantees.

!!! warning "If `Random` is declared, it must be the last parameter."

### `@WithStringMapper`

This annotation allows you to specify a custom `Function` for converting string
values to a type that is not supported out of the box.

For example, suppose we need a specific property as a byte array:

```java linenums="1" hl_lines="4 5"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {

    @WithStringMapper(StringByteArrayMapper.class)
    FeedSpec<byte[]> firstName();

    class StringByteArrayMapper implements Function<String, byte[]> {
        public byte[] apply(String input) {
            return input.getBytes();
        }
    }
}
```
!!! attention ""
    <lnum>4</lnum> Specifies the function class for the mapping.<br/>
    <lnum>5</lnum> The type `byte[]` is the type returned by the mapping function.<br/>

`@WithStringMapper` can also be used with methods annotated with `@AliasSpec`:

```java linenums="1" hl_lines="4 8"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {

    FeedSpec<String> firstName();

    @WithStringMapper(StringByteArrayMapper.class)
    @AliasSpec("firstName")
    FeedSpec<byte[]> firstNameAsBytes();
}
```

!!! warning "`@WithStringMapper` is ignored when applied to `@FunctionSpec`, `@GeneratedSpec`, or `@TemplateSpec` spec methods."


### `@WithPostProcessor`

This annotation enables post-processing of values returned by feed specs using
an implementation of the `PostProcessor` interface:

```java linenums="1"
public interface PostProcessor<T> {
    T process(T input, Random random);
}
```

Using the `PersonFeed` as an example, a post-processor can be used to convert names to uppercase:

```java linenums="1"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {

    @WithPostProcessor(UpperCaseConverter.class)
    FeedSpec<String> firstName();

    class UpperCaseConverter implements PostProcessor<String> {
        public String process(String input, Random random) {
            return input.toUpperCase();
        }
    }
}
```

Invoking the `firstName()` method using the `persons.csv` defined earlier produces
the following output:

```java linenums="1"
PersonFeed personFeed = Instancio.createFeed(PersonFeed.class);

personFeed().firstName().list(3); // [JOHN, ALICE, BOB]
```

The `@WithPostProcessor` annotation can be combined with any other annotation
described earlier. In addition, a spec method can define multiple post-processors.
This is shown in the following example, where two post-processors
are applied to the `@TemplateSpec`:

```java linenums="1"
@WithPostProcessor({UpperCaseConverter.class, QuoteAppener.class})
@TemplateSpec("${firstName} ${lastName}")
FeedSpec<String> fullName();
```

The above snippet will result in the following output:

```java linenums="1"
personFeed().fullName().list(3); // ["JOHN DOE", "ALICE SMITH", "BOB BROWN"]
```

!!! info "Post-processors can also be used for fuzzing the data using the `Random` instance provided as the second argument."


### `@NullableSpec`

The `@NullableSpec` annotation is used to indicate that specific feed specs can return null values.
This annotation can be combined with any of the other annotations mentioned earlier.
When a feed spec is marked as nullable, its corresponding method may randomly produce null values.
For example:

```java linenums="1"
@NullableSpec
FeedSpec<Gender> gender();
```

Invoking the `gender()` method may yield results like:

```java linenums="1"
personFeed().gender().get(); // MALE
personFeed().gender().get(); // null
// snip...
```

This allows for variability in data generation scenarios where `null` values are valid or desired outputs.

## Feed Configuration

This section outlines configuration options available for feeds.
Configuration can be specified through (in order of precedence, from highest to lowest):

- **Builder API** during feed creation.
- **Annotations** within a custom feed interface.
- **Settings** via the `Settings` class or `instancio.properties`.

### Feed Data Source

All feeds require a data source to be specified.
For custom feeds that extend the `Feed` interface, this can be achieved using the `@Feed.Source` annotation.
Alternatively, the data source can be specified (or overridden) using the builder API.
This table summarises the options:

| `@Feed.Source`<br/> attribute | Builder API       | Description                                  |
|-------------------------------|-------------------|----------------------------------------------|
| `string`                      | `ofString()`      | Provides data as a `String`                  |
| `file`                        | `ofFile()`        | Specifies the path to a file                 |
| `resource`                    | `ofResource()`    | Refers to a classpath resource               |
| `-`                           | `ofInputStream()` | Provides data as an `InputStream`            |
| `-`                           | `of(Class)`       | Uses a custom Feed class with `@Feed.Source` |

It's important to note that the builder API can override the data source specified by `@Feed.Source`.
For example, consider the `PersonFeed` interface defined with a default resource:

```java linenums="1" hl_lines="1"
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {
    // feed spec methods...
}
```

To reuse `PersonFeed` with an alternative data source:

```java linenums="1" hl_lines="2 6"
PersonFeed personFeed = Instancio.ofFeed(PersonFeed.class)
    .withDataSource(source -> source.ofResource("another-persons.csv"))
    .create();

List<Person> persons = Instancio.ofList(Person.class)
    .applyFeed(all(Person.class), personFeed)
    .create();
```
!!! attention ""
    <lnum>2</lnum> Specify an alternative resource.<br/>
    <lnum>6</lnum> `Person` data will be populated using `another-persons.csv`.<br/>


The `applyFeed()` method also supports specifying the data source directly,
without creating a custom `Feed` class:

```java linenums="1"
Path feedPath = Paths.get("/path/to/persons.csv");

Person person = Instancio.of(Person.class)
    .applyFeed(all(Person.class), feed -> feed.ofFile(feedPath))
    .create();
```

### Feed Data Access

All the examples above produced feed data in the same order as they are defined
in the `persons.csv` data file. This behaviour is controlled by the
`Keys.FEED_DATA_ACCESS` setting which offers two options:

- `FeedDataAccess.RANDOM` - data is provided in random order.
- `FeedDataAccess.SEQUENTIAL` - data is provided in the order it appears in the feed (default behaviour).

The default setting can be configured via `Settings` or globally in `instancio.properties`.

!!! tip "When `SEQUENTIAL` mode is selected, consider setting `Keys.FEED_DATA_END_ACTION` to define how the end of the data feed should be handled."

When extending the `Feed` interface, the behaviour can be specified using the `@Feed.DataAccess` annotation,
which takes precedence over settings:

```java linenums="1" hl_lines="1"
@Feed.DataAccess(FeedDataAccess.RANDOM)
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {}
```

Additionally, the behaviour can be overridden using the builder API when creating a feed instance.
This method allows overriding the value set via settings or annotations:

```java linenums="1" hl_lines="2"
PersonFeed personFeed = Instancio.ofFeed(PersonFeed.class)
    .dataAccess(FeedDataAccess.RANDOM)
    .create();
```

Similarly, when using `applyFeed()`, the same method is available for specifying data access behaviour:

```java linenums="1" hl_lines="3"
Person person = Instancio.of(Person.class)
        .applyFeed(all(Person.class), feed -> feed.of(PersonFeed.class)
                .dataAccess(FeedDataAccess.RANDOM))
    .create();
```

### Feed Data End

This setting determines the behaviour when the end of the feed is reached while generating data.
It applies only if `Keys.FEED_DATA_ACCESS` is set to `FeedDataAccess.SEQUENTIAL`.
There are two supported values:

- `FeedDataEndAction.FAIL` - throws an exception when the end of the feed is reached.
- `FeedDataEndAction.RECYCLE` - recycles the data, starting from the beginning of the feed. 

You can also specify this behaviour using the builder API:

```java linenums="1" hl_lines="2"
PersonFeed personFeed = Instancio.ofFeed(PersonFeed.class)
    .onDataEnd(FeedDataEndAction.RECYCLE)
    .create();
```

Similarly, when using the `applyFeed()` method, you can specify the data end action:

```java linenums="1" hl_lines="3"
Person person = Instancio.of(Person.class)
        .applyFeed(all(Person.class), feed -> feed.of(PersonFeed.class)
                .onDataEnd(FeedDataEndAction.RECYCLE))
    .create();
```

### Feed Data Format

Instancio supports data feeds in both CSV and JSON formats. Using JSON feeds requires
`jackson-databind` to be included in your project's dependencies (Instancio does
not provide this dependency transitively):

```xml
<dependency>
    <groupId>tools.jackson.core</groupId>
    <artifactId>jackson-databind</artifactId>
    <version>${jackson-databind-version}</version>
</dependency>
```

By default, Instancio uses `CSV` as the data format. However, you can modify this behavior
using the `Keys.FEED_FORMAT_TYPE` setting.

To specify the data format for a custom feed interface, you can use the `@Feed.FormatType` annotation:

```java linenums="1" hl_lines="1"
@Feed.FormatType(FeedFormatType.JSON)
@Feed.Source(resource = "persons.json")
interface PersonFeed extends Feed {}
```

Alternatively, the format can be set using the builder API:

```java linenums="1" hl_lines="2"
PersonFeed personFeed = Instancio.ofFeed(PersonFeed.class)
    .formatType(FeedFormatType.JSON)
    .create();
```

or using the `applyFeed()` method:

```java linenums="1" hl_lines="3"
Person person = Instancio.of(Person.class)
    .applyFeed(all(Person.class), feed -> feed.of(PersonFeed.class)
                .formatType(FeedFormatType.JSON))
    .create();
```

#### Format Options

The CSV format allows for configuring various options to customise how data is interpreted:

- Delimiter Character: Specifies the character used to separate fields in the CSV data.
- Comment Prefix: Comments are disabled by default. Use `commentPrefix(String)` to skip lines
  starting with the specified prefix. To restore the previous behaviour, use `commentPrefix("#")`.
- Whitespace Trimming: Controls whether leading and trailing whitespace around fields should be trimmed.

These options enable defining data in a customised CSV format, as shown in the example below:

```java linenums="1"
String data = """
    | firstName  | lastName  | dateOfBirth  | gender |
    |------------|-----------|--------------|--------|
    | John       | Doe       | 2001-11-22   | MALE   |
    | Alice      | Smith     | 1977-07-15   | FEMALE |
    | Bob        | Brown     | 1999-12-01   | MALE   |
    |- snip...
    """;

Feed personFeed = Instancio.ofFeed(Feed.class)
    .withDataSource(source -> source.ofString(data))
    .formatOptions(format -> format.csv()
            .commentPrefix("|-")
            .delimiter('|'))
    .create();
```

!!! tip "The `formatOptions()` method is also available when using the `applyFeed()` builder API."

### Feed Tags

Feeds in Instancio support tagging, which allows grouping data by a specific _tag key_
and filtering it by _tag values_.

For feeds that extend the `Feed` interface, you can specify the tag key using the `@Feed.TagKey` annotation:

```java linenums="1" hl_lines="1"
@Feed.TagKey("gender")
@Feed.Source(resource = "persons.csv")
interface PersonFeed extends Feed {}
```

With the tag key defined, you can generate a list of `Person` objects,
filtering for those where the `gender` tag value is `FEMALE`, for example:

```java linenums="1" hl_lines="3"
List<Person> persons = Instancio.ofList(Person.class)
    .applyFeed(all(Person.class), feed -> feed.of(PersonFeed.class)
            .withTagValue("FEMALE"))
    .create();

// Output:
// [Person[id=9485, firstName="Alice", lastName="Smith", dateOfBirth=1977-07-15, gender=FEMALE],
//  ...snip...]
```

You can also specify the tag key using the builder API,
which overrides the `@Feed.TagKey` annotation (if present):

```java linenums="1" hl_lines="3 4"
List<Person> persons = Instancio.ofList(Person.class)
    .applyFeed(all(Person.class), feed -> feed.of(PersonFeed.class)
            .withTagKey("gender")
            .withTagValue("FEMALE"))
    .create();
```

In addition, Instancio provides settings (`Keys.FEED_TAG_KEY` and `Keys.FEED_TAG_VALUE`)
to configure default tag key and value settings, which can be overridden as needed.
By default, these settings are `null`.

!!! tip "If the feed includes an 'id' column, tagging allows selecting specific records based on their 'id'."

# Configuration

Instancio configuration is encapsulated by the {{Settings}} class, a map of keys and corresponding values.
The `Settings` class provides a few static methods for creating settings.

``` java linenums="1" title="Settings static factory methods"
Settings.create()
Settings.defaults()
Settings.from(Map<Object, Object> map)
Settings.from(Settings other)
```
!!! attention ""
    <lnum>1</lnum> Creates a new instance of blank settings.<br/>
    <lnum>2</lnum> Creates a new instance containing default settings.<br/>
    <lnum>3</lnum> Creates settings from a `Map` or `java.util.Properties`.<br/>
    <lnum>4</lnum> Creates a copy of `other` settings (a clone operation).

Settings can be overridden programmatically, through a properties file, system properties, or environment variables.

!!! info
    To inspect all the keys and default values, simply: `System.out.println(Settings.defaults())`

## Overriding Settings Programmatically

To override programmatically, an instance of `Settings` can be passed in to the builder API:

``` java linenums="1" title="Supplying custom settings" hl_lines="2 5 8"
Settings overrides = Settings.create()
    .set(Keys.COLLECTION_MIN_SIZE, 10)
    .set(Keys.STRING_ALLOW_EMPTY, true)
    .set(Keys.SEED, 12345L) // seed is of type long (note the 'L')
    .lock();

Person person = Instancio.of(Person.class)
    .withSettings(overrides)
    .create();
```

!!! attention ""
    <lnum>2</lnum> The {{Keys}} class provides static fields for all the keys supported by Instancio.<br/>
    <lnum>5</lnum> The `lock()` method makes the settings instance immutable. This is an optional method call.
    It can be used to prevent modifications if settings are shared across multiple methods or classes.<br/>
    <lnum>8</lnum> The passed-in settings instance will override default settings.

!!! attention "Range settings auto-adjust"
    When updating range settings, such as `COLLECTION_MIN_SIZE` and `COLLECTION_MAX_SIZE`,
    the range bound is auto-adjusted if the new minimum is higher than the current maximum, and vice versa.


The {{Keys}} class defines a _property key_ for every key object, for example:

- `Keys.COLLECTION_MIN_SIZE` -> `"collection.min.size"`
- `Keys.STRING_ALLOW_EMPTY`  -> `"string.allow.empty"`

Using these property keys, configuration values can also be overridden using a properties file.


## Overriding Settings Using a Properties File

You can customize default behavior globally by using an `instancio.properties` file.
Instancio automatically detects and loads this file when it is located at the root of the classpath
(typically `src/test/resources`).

Below is a sample configuration file for reference.
For a comprehensive list of all supported properties and detailed descriptions,
please refer to the {{Keys}} Javadoc.

{% include "includes/instancio-properties-sample.md" %}

### Using a Different Properties File

To load a different file instead of `instancio.properties`, set the `instancio.config.file`
system property or the `INSTANCIO_CONFIG_FILE` environment variable:

```sh
INSTANCIO_CONFIG_FILE=/path/to/instancio-ci.properties
```

The value is a file system path, and the file extension does not matter.
Relative paths are resolved against the working directory, which for Maven Surefire and Gradle
is the directory of the module being tested, so prefer absolute paths in multi-module builds.
When both are set, the system property takes precedence. An empty value is ignored.
If the file does not exist, an error is thrown.

## Overriding Settings Using System Properties and Environment Variables

Any property key can also be set as a system property prefixed with `instancio.`,
or as an environment variable prefixed with `INSTANCIO_`, with the rest of the key
in upper case and dots replaced by underscores:

| Properties file        | System property                    | Environment variable          |
|------------------------|------------------------------------|-------------------------------|
| `seed`                 | `-Dinstancio.seed`                 | `INSTANCIO_SEED`              |
| `string.min.length`    | `-Dinstancio.string.min.length`    | `INSTANCIO_STRING_MIN_LENGTH` |
| `subtype.<class name>` | `-Dinstancio.subtype.<class name>` | not supported                 |

Empty values are ignored, so a CI variable that expands to nothing leaves the setting unchanged.

Environment variable names can be all upper case (`INSTANCIO_SEED`) or all lower case (`instancio_seed`);
if both are set, the upper-case one takes precedence. Names in mixed case are ignored.
This also applies to `INSTANCIO_CONFIG_FILE`.

Environment variable names are converted back to property keys by lower-casing them,
so custom keys can only be set this way if their property key is lower case and contains no underscores.
For the same reason, subtypes cannot be mapped via environment variables:
an `INSTANCIO_SUBTYPE_*` variable is reported as an error.
Since `instancio.config.file` selects the properties file, a custom key named `config.file`
can only be set in the properties file itself.

!!! warning
    Global settings are read once, when Instancio is first used.
    Calling `System.setProperty()` after that has no effect.

## Settings Precedence

Instancio layers settings on top of each other, each layer overriding the previous ones.
This is done in the following order:

1. `Settings.defaults()`
1. Settings from `instancio.properties` (or the file specified by `instancio.config.file`)
1. Settings from `INSTANCIO_*` environment variables
1. Settings from `instancio.*` system properties
1. Settings injected using `@WithSettings` annotation when using `InstancioExtension` (see [Settings Injection](#settings-injection))
1. Settings supplied using the builder API's {{withSettings}} method

In the absence of any other configuration, Instancio uses defaults as returned by `Settings.defaults()`. If `instancio.properties` is found at the root of the classpath, it will override the defaults. Environment variables and system properties override the properties file. Finally, settings can also be overridden at runtime using `@WithSettings` annotation or {{withSettings}} method. The latter takes precedence over everything else.

# Instancio Service Provider Interface

The {{InstancioServiceProvider}} interface allows customising how objects are created and populated.
It defines the following methods, which return `null` by default and can be overridden as needed:

- `GeneratorProvider getGeneratorProvider()`
- `AnnotationProcessor getAnnotationProcessor()`
- `SetterMethodResolver getSetterMethodResolver()`
- `TypeResolver getTypeResolver()`
- `TypeInstantiator getTypeInstantiator()`

An implementation of `InstancioServiceProvider` can be registered by creating
a file named `org.instancio.spi.InstancioServiceProvider` under `/META-INF/services/`.
The file should contain the fully-qualified name of the implementation class, for example:

``` title="/META-INF/services/org.instancio.spi.InstancioServiceProvider"
org.example.InstancioServiceProviderImpl
```

## `GeneratorProvider`

This interface allows mapping a `Node` to a `GeneratorSpec`:

```java
interface GeneratorProvider {
    GeneratorSpec<?> getGenerator(Node node, Generators gen);
}
```

The `Generators` parameter provides access to built-in generators.
This is the same class that is provided to the `generate()` method.

The `Node` object represents a class and/or field in the node hierarchy,
for example:

- `Person.dateOfBirth` node will have the target class `LocalDate` and the `java.lang.reflect.Field` `dateOfBirth`
- the collection element node of `List<Phone>` will have the target class `Phone` and a `null` field

### Use Case

The main use case for implementing the `GeneratorProvider` is to have generators resolved automatically.
For example, the following implementation generates maximum string length based on the `length` attribute
of the JPA `@Column` annotation.

!!! info "More on JPA"
    From version `3.3.0` Instancio supports this functionality out-of-the-box. See the [JPA section](#jpa) for more details.

```java linenums="1" hl_lines="13 16"
import jakarta.persistence.Column;

public class GeneratorProviderImpl implements GeneratorProvider {

    @Override
    public GeneratorSpec<?> getGenerator(final Node node, final Generators gen) {
        Field field = node.getField();
        Class<?> targetClass = node.getTargetClass();

        if (targetClass == String.class && field != null) {
            Column column = field.getDeclaredAnnotation(Column.class);
            if (column != null) {
                return gen.string().maxLength(column.length());
            }
        }
        return null;
    }
}
```
!!! attention ""
    <lnum>13</lnum> Set maximum string length based on the `length` attribute.<br/>
    <lnum>16</lnum> Returning `null` means a value will be generated using built-in generators.<br/>

Assuming the following entity:

```java linenums="1"
class Phone {
    @Column(length = 3)
    String countryCode;

    @Column(length = 15)
    String number;
}
```

Calling `Instancio.create()` should produce string lengths that conform to the schema:

```java linenums="1"
Phone phone = Instancio.create(Phone.class);
assertThat(phone.getCountryCode()).hasSizeLessThanOrEqualTo(3);
assertThat(phone.getNumber()).hasSizeLessThanOrEqualTo(15);
```

Using the API methods `set()`, `supply()`, or `generate()`
it is still possible to override values using the API if needed:

```java linenums="1"
Phone phone = Instancio.of(Phone.class)
    .generate(field(Phone::getNumber), gen -> gen.string().length(20))
    .create();
```

## `AnnotationProcessor`

!!! info "Experimental API `@since 4.5.0`"

This interface allows processing custom annotations:

```java
interface AnnotationProcessor {
    // no methods to implement
}
```

It has no methods to implement. Instead, it relies on user-defined methods marked with
the `@AnnotationHandler` annotation. The accepted signatures for `@AnnotationHandler` methods are:

```java
@AnnotationHandler
void example(Annotation annotation, GeneratorSpec<?> spec, Node node)

@AnnotationHandler
void example(Annotation annotation, GeneratorSpec<?> spec)
```

The `annotation` and `spec` parameters can be subtypes `java.lang.annotation.Annotation`
and `org.instancio.generator.GeneratorSpec`, respectively.
The `node` parameter is optional, and can be omitted if it's not needed.

### Use Case

The main use case for implementing the `AnnotationProcessor` is to customise generated values
based on custom annotations. Let's assume we have the following annotations and a POJO:

```java linenums="1"  hl_lines="13 14"
@Target({ElementType.FIELD, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface Hex {
    int length();
}

@Retention(RetentionPolicy.RUNTIME)
public @interface MapWithKeys {
    String[] value();
}

class Pojo {
    @MapWithKeys({"foo", "bar"})
    private Map<String, @Hex(length = 10) String> map;
}
```
!!! attention ""
<lnum>13</lnum> The `@MapWithKeys` annotation specifies that a given `Map` must contain given keys.<br/>
<lnum>14</lnum> the `@Hex` annotation denotes that a string must be a hexadecimal value of the specified `length()`.<br/>


Our `Pojo` declares a `Map` that should contain hexadecimal strings as values.
The keys can be arbitrary strings, but the map should contain `foo` and `bar`.
To achieve this, we can implement an `AnnotationProcessor` as shown below.

```java linenums="1" hl_lines="3 4 8 9"
public class AnnotationProcessorImpl implements AnnotationProcessor {

    @AnnotationHandler
    void withKeys(MapWithKeys annotation, MapGeneratorSpec<String, ?> mapSpec) {
        mapSpec.withKeys(annotation.value());
    }

    @AnnotationHandler
    void hexString(Hex annotation, StringGeneratorSpec stringSpec) {
        stringSpec.hex().length(annotation.length());
    }
}
```
!!! attention ""
<lnum>3,8</lnum> methods must be annotated with `@AnnotationHandler`.<br/>
<lnum>4,9</lnum> the third parameter (`Node`) is omitted as it's not needed in this example.<br/>

Instancio will use methods marked with `@AnnotationHandler` to process the annotations.
The first argument must be the annotation, and the second is the `GeneratorSpec`
applicable to the annotated type (to find the specific spec interface, see the
`org.instancio.generator.specs` package [Javadoc]({{javadoc_base_core}}/generator/specs/package-summary.html)
or the `org.instancio.generators.Generators` class).

Once the above is in place, the following snippet:

```java
Pojo pojo = Instancio.create(Pojo.class);
```

should produce output similar to:

```
Pojo[map={bar=2F5E92847B, NGJKQBQ=25F845DB67, foo=824D732CAA, ODDVXUPESM=2EDB5EB46A}]
```

It should be noted that the `AnnotationProcessor` can only be used to customise
existing generators. To define a custom `Generator` for a given annotation,
use a custom [`GeneratorProvider`](#generatorprovider).

The only exception is `nullable()` on types without a built-in generator, such as POJOs and records.
For these types, Instancio only invokes `@AnnotationHandler` methods that declare `NullableGeneratorSpec`
as the spec parameter. For example, with the following handler, fields annotated
with `@Nullable` will sometimes be `null`, regardless of the field's type:

```java
@AnnotationHandler
void nullable(Nullable annotation, NullableGeneratorSpec<?> spec) {
    spec.nullable();
}
```

Handlers that declare a different spec type, including `GeneratorSpec`, are not invoked for these types.

Annotation handlers are not invoked for fields whose values are specified using `set()`, `supply()`, or `generate()`.
To make such fields nullable, use {{withNullable}} instead.

## `SetterMethodResolver`

This interface is for providing custom resolution of setter methods from fields
when `Keys.ASSIGNMENT_TYPE` is set to `AssignmentType.METHOD`:

```java
interface SetterMethodResolver {
    Method getSetter(Node node);
}
```

### Use Case

Out of the box, Instancio can resolve setter methods from fields assuming method names
follow standard naming conventions (see [Assignment Settings](#assignment-settings) for details).
A custom `SetterMethodResolver` implementation allows tests to use `AssignmentType.METHOD`
with applications that follow non-standard naming conventions.

Consider the following example, where the POJO has a field prefixed with an underscore.
The goal is to populate the POJO via the setter method as it contains some logic:

```java linenums="1"
class Pojo {
    private String _value;

    public String getValue() {
        return _value;
    }

    public void setValue(String value) {
        this._value = value.length() + ":" + value;
    }
}
```

However, the field name `_value` does not map to method name `setValue()`.
Therefore, the setter will not be resolved, and the value will be populated
via field assignment as a fallback. A custom `SetterMethodResolver` can be
implemented to handle this case as shown below.

```java linenums="1" title="Resolves setter method names for fields prefixed with an underscore " hl_lines="14 16"
public class SetterMethodResolverImpl implements SetterMethodResolver {

    @Override
    public Method getSetter(Node node) {
        Field field = node.getField();

        // discard the '_' prefix
        char[] ch = field.getName().substring(1).toCharArray();
        ch[0] = Character.toUpperCase(ch[0]);

        String methodName = "set" + new String(ch);

        return Arrays.stream(field.getDeclaringClass().getDeclaredMethods())
                .filter(m -> m.getName().equals(methodName))
                .findFirst()
                .orElse(null);
    }
}
```
!!! attention ""
    <lnum>14</lnum> For brevity, matching is done by name only, ignoring parameter types.<br/>
    <lnum>16</lnum> Returning `null` means built-in method resolvers will be used as a fallback.<br/>

With the above in place, the `Pojo` can be created as follows:

```java linenums="1"
Settings settings = Settings.create()
    .set(Keys.ASSIGNMENT_TYPE, AssignmentType.METHOD);

Pojo pojo = Instancio.of(Pojo.class)
    .withSettings(settings)
    .create();

// Sample output: Pojo[_value="5:EVHKT"]
```

## `TypeResolver`

This interface allows mapping a type to a subtype:

```java
interface TypeResolver {
    Type getSubtype(Node node);
}
```

The subtype mapping uses the same mechanism as the `subtype()` API method.

The method receives a `Node` representing the type being resolved.
This provides richer context than just the raw class, including:

- `node.getTargetClass()` — the raw class to resolve a subtype for
- `node.getField()` — the field this node represents, if any
- `node.getParent()` — the parent node in the object graph
- `node.getSetter()` — the setter method, if `ASSIGNMENT_TYPE=METHOD`

The return type is `java.lang.reflect.Type` allows returning a `Class`,
such as `List.class` as well as parameterised types such as `List<String>`.

### Use Case

The primary use case for implementing the `TypeResolver` is to resolve subtypes automatically.
By default, Instancio does not resolve the implementation class if given an abstract type.
Instead, the implementation class must be specified manually.
This can be done either via the `subtype()` method:

```java linenums="1"
Animal animal = Instancio.of(Animal.class)
    .subtype(all(Animal.class), Cat.class)
    .create();
```

or via `Settings`:

```java linenums="1"
Settings settings = Settings.create()
    .mapType(Animal.class, Cat.class);

Animal animal = Instancio.of(Animal.class)
    .withSettings(settings)
    .create();
```

Using `TypeResolver`, the subtype can be resolved automatically:

```java linenums="1"
public class TypeResolverImpl implements TypeResolver {

    @Override
    public Type getSubtype(final Node node) {
        if (node.getTargetClass() == Animal.class) {
            return Cat.class;
        }
        return null;
    }
}
```

Then calling `Instancio.create()` should use the specified subtype:

```java linenums="1"
Animal animal = Instancio.create(Animal.class);
assertThat(animal).isExactlyInstanceOf(Cat.class);
```

!!! info "Scanning the Classpath"
    Using `TypeResolver` it is also possible to resolve implementation classes
    via classpath scanning, for example, using a third-party library.
    For a sample implementation, see [`type-resolver-sample`](https://github.com/instancio/instancio-samples).

## `TypeInstantiator`

This interface is for providing custom instantiation logic for classes that
Instancio is unable to instantiate out-of-the-box:

```java
interface TypeInstantiator {
    Object instantiate(Class<?> type);
}
```

By default, Instancio instantiates a class via constructor, passing in generated values
(see [Instantiation via Constructor](#instantiation-via-constructor)).
If a suitable constructor cannot be resolved, Instancio attempts to instantiate
the class using the default constructor. If the default constructor is unavailable
or fails (for example, the constructor throws an exception), it resorts to JDK-specific
approaches, such as using `sun.misc.Unsafe`, and finally to invoking a constructor
with the least number of parameters, passing in default values.
There may be situations where all the listed options fail, which would result in `null` values
being generated. Using `TypeInstantiator` allows plugging in custom instantiation logic.

# Troubleshooting

## Debugging

Instancio uses [SLF4J](https://www.slf4j.org) for logging. Most of the messages are logged
at `DEBUG` or `TRACE` level. Logging information can be useful when Instancio produces an error
or does not generate expected values.

In addition to internal logs under the `org.instancio.internal` package,
Instancio provides several user-facing logging categories.
The table below summarises these categories and their corresponding log levels:

| Level   | Category                                                                                                                                                     |
|---------|--------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `WARN`  | **`org.instancio.log.constructor.bypassed`**{ title="Logs a message when instantiating an object via constructor fails and Instancio bypasses the constructor, creating the object without invoking it." } |
| `WARN`  | **`org.instancio.log.max.depth.reached`**{ title="Logs a message when the maximum object graph depth limit is reached." }                                    |
| `WARN`  | **`org.instancio.log.max.generation.attempts.reached`**{ title="Logs a message when the maximum number of generation attempts is reached." }                 |
| `DEBUG` | **`org.instancio.log.properties`**{ title="Logs which properties file, environment variables and system properties the global settings were loaded from." } |
| `TRACE` | **`org.instancio.log.seed`**{ title="Logs the effective seed value and its source." }                                                                        |
| `TRACE` | **`org.instancio.log.settings`**{ title="Logs the current Settings configuration." }                                                                         |
| `WARN`  | **`org.instancio.log.suppressed.error`**{ title="Logs exceptions that were suppressed instead of thrown, typically when Keys.FAIL_ON_ERROR is disabled." }   |
| `WARN`  | **`org.instancio.log.test.failure.seed`**{ title="Logs a summary of the seeds of all failed tests at the end of the test run." }   |


In addition to logging, the builder API provides the `verbose()` method that outputs
current settings as well as the internal model containing the node hierarchy to
standard output. For example:

```java linenums="1" hl_lines="2"
List<Phone> result = Instancio.ofList(Phone.class)
    .verbose()
    .create();
```

will produce (ignoring settings output for brevity):

``` linenums="1"
// snip...

### Node hierarchy

Format: <depth:class: field>

<0:List>
 └──<1:Phone>
     ├──<2:Phone: String countryCode>
     └──<2:Phone: String number>

 -> Node max depth ........: 2
 -> Model max depth .......: 8
 -> Total nodes ...........: 4
 -> Seed ..................: 2699444350509138652
```
!!! attention ""
    <lnum>12</lnum> maximum depth of the object.<br/>
    <lnum>13</lnum> configured maximum depth up to which values will be generated.<br/>
    <lnum>14</lnum> total number of nodes the root type contains.<br/>
    <lnum>15</lnum> seed that was used to populate the data.<br/>

The `verbose()` method can be particularly useful when working with deep, complex class
hierarchies that contain many fields, collections, and cyclic relationships.
For example, some APIs such as `assign()` and `emit()` require that a given selector
matches exactly one target. The node hierarchy can be used to troubleshoot cases
where the selector happens to match more than one target. The visual representation
makes it easier to fine-tune the selector by specifying selector [scope](#selector-scopes)
or [depth](#selector-depth).


## Error Handling

The default behaviour of Instancio is to fully populate an object, up to a certain depth.
In case of internal errors, Instancio will still attempt to return an object, though some
fields or collections may not be fully populated.

Consider the following somewhat contrived example:

```java linenums="1" title="An impossible Set"
Set<Boolean> set = Instancio.ofSet(Boolean.class)
    .size(10)
    .create();
```

Since  it is not possible to create a `Set` of 10 booleans, Instancio will generate a set of size 2,
containing values `true` and `false`. However, internally, this use case will produce an exception
that is suppressed by default. At `DEBUG` log level, Instancio will report the following:

```
Suppressed error because Keys.FAIL_ON_ERROR (fail.on.error) is disabled.
-> To propagate the error, set Keys.FAIL_ON_ERROR setting to true.
-> To display the stack trace, run in verbose() mode or with TRACE logging.

org.instancio.exception.InstancioException: Internal error occurred creating an object.

Internal errors are suppressed by default and
can be ignored if not applicable to the current test
 -> at com.example.ExampleTest(ExampleTest.java:123)

Reason: unable to populate Collection of size 10: class Set<Boolean> (depth=0)
```

As the message suggests, the `Keys.FAIL_ON_ERROR` setting can be enabled to propagate
internal errors. This can be done via the `Settings` API or configuration file:

```properties title="instancio.properties"
fail.on.error=true
```

# Seed

Before creating an object, Instancio initialises a random seed value.
This seed value is used internally by the pseudorandom number generator, that is, `java.util.Random`.
Instancio ensures that the same instance of the random number generator is used throughout object creation, from start to finish.
This means that Instancio can reproduce the same object again by using the same seed.
This feature allows reproducing failed tests (see the section on [reproducing tests with JUnit](#reproducing-failed-tests)).

In addition, Instancio handles classes like `UUID` and `LocalDateTime`,
where a minor difference in values can cause an object equality check to fail.
These classes are generated in such a way, that for a given seed value, the generated values will be the same.
To illustrate with an example, we will use the following `SamplePojo` class.

``` java linenums="1" title="Sample POJO"
class SamplePojo {
    private UUID uuid;
    private LocalDateTime localDateTime;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SamplePojo)) return false;
        SamplePojo p = (SamplePojo) o;
        return uuid.equals(p.uuid) && localDateTime.equals(p.localDateTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uuid, localDateTime);
    }
}
```

By supplying the same seed value, the same object is generated:

``` java linenums="1" title="Generating two SamplePojo instances with the same seed"
final long seed = 123;

SamplePojo pojo1 = Instancio.of(SamplePojo.class)
    .withSeed(seed)
    .create();

SamplePojo pojo2 = Instancio.of(SamplePojo.class)
    .withSeed(seed)
    .create();

assertThat(pojo1).isEqualTo(pojo2);
```

If the objects are printed, both produce the same output:

```
SamplePojo(
  uuid=3bf992ad-1121-36a2-826d-94112bf1d82b,
  localDateTime=2069-10-15T10:28:31.940
)
```

!!! warning "While the generated values are the same, it is not recommended to write assertions using hard-coded values."

## Specifying Seed Value

By default, if no custom seed is specified, Instancio generates a random seed value.
Therefore, each execution results in different outputs.
This behaviour can be overridden by specifying a custom seed using any of the options below.
These are ranked from highest to lowest precedence:

1. {{withSeed}}  method of the builder API
1. {{withSettings}} or {{withSetting}} method of the builder API using `Keys.SEED`
1. `@WithSettings` annotations (requires [`InstancioExtension`](#junit-framework-integration))
1. `@Seed` annotation  (requires [`InstancioExtension`](#junit-framework-integration))
1. global seed from `instancio.properties`, an environment variable, or a system property (see [Global Seed](#global-seed) for details)
1. random seed

Precedence rules are summarised in the following table, where each number represents a seed value,
and `R` represents a random seed.

| Random<br>seed | Global<br>seed | `@Seed` | `@WithSettings` | `.withSettings()` | `.withSeed()` | Actual<br>seed |
|:--------------:|:--------------:|:-------:|:---------------:|:-----------------:|:-------------:|:--------------:|
|       R        |       5        |    4    |        3        |         2         |     **1**     |     **1**      |
|       R        |       5        |    4    |        3        |       **2**       |       -       |     **2**      |
|       R        |       5        |    4    |      **3**      |         -         |       -       |     **3**      |
|       R        |       5        |  **4**  |        -        |         -         |       -       |     **4**      |
|       R        |     **5**      |    -    |        -        |         -         |       -       |     **5**      |
|     **R**      |       -        |    -    |        -        |         -         |       -       |     **R**      |


### `@WithSettings` seed

When a seed is specified via `@WithSettings`, all objects generated
within the test class are created using the given seed.
For this reason, if two objects of the same type are created, both instances will be identical, for example:

```java linenums="1"
@ExtendWith(InstancioExtension.class)
class ExampleTest {

    @WithSettings
    private final Settings settings = Settings.create()
            .set(Keys.SEED, 12345L);

    @Test
    void example() {
        Pojo pojo1 = Instancio.create(Pojo.class);
        Pojo pojo2 = Instancio.create(Pojo.class);

        assertThat(pojo1).isEqualTo(pojo2);
    }
}
```

This is because the above snippet is equivalent to:

```java linenums="1"
@ExtendWith(InstancioExtension.class)
class ExampleTest {

    @Test
    void example() {
        Settings settings = Settings.create()
                .set(Keys.SEED, 12345L);

        Pojo pojo1 = Instancio.of(Pojo.class)
                .withSettings(settings)
                .create();

        Pojo pojo2 = Instancio.of(Pojo.class)
                .withSettings(settings)
                .create();

        assertThat(pojo1).isEqualTo(pojo2);
    }
}
```



### Global Seed

A global seed can be specified in `instancio.properties` using the `seed` property key:

```properties
seed=9283754
```

or, as with any other setting, using `-Dinstancio.seed=9283754` or `INSTANCIO_SEED=9283754`
(see [Overriding Settings Using System Properties and Environment Variables](#overriding-settings-using-system-properties-and-environment-variables)).

There are some important differences in how the global seed works depending on whether
tests declare the `InstancioExtension`.

#### Global Seed Without the `InstancioExtension`

When tests are run without the extension, the same `Random` instance is used across all test classes and methods.
Therefore, generated data is affected by the order in which test methods are run.

Let's assume the global seed produces the following output if `test1` is run first:

```java linenums="1"
class ExampleTest {
    @Test
    void test1() {
        String s1 = Instancio.create(String.class); // Output: "FCGVRXSUU"
    }

    @Test
    void test2() {
        String s2 = Instancio.create(String.class); // Output: "OCNVRBX"
    }
}
```

If `test2` were to run first, then `s2` will be `FCGVRXSUU` and `s1` will be `OCNVRBX`.

In short, when using the global seed _without_ the `InstancioExtension`, the generated data is static for:

- a given test method, or
- a set of test methods that are run in a particular order

For this reason, using a global seed without the extension is not recommended,
as it makes it harder to reproduce the data in case of test failure.

#### Global Seed With the `InstancioExtension`

When using the extension, each test method gets its own instance of `Random` initialised
with the global seed. As a result, generated data is not affected by the order
in which test methods are run.

For example, the following snippet will always produce the same output:

```java linenums="1" hl_lines="1"
@ExtendWith(InstancioExtension.class)
class ExampleTest {
    @Test
    void T1() {
        String t1 = Instancio.create(String.class); // Output: "FCGVRXSUU"
    }

    @Test
    void T2() {
        String t2 = Instancio.create(String.class); // Output: "FCGVRXSUU"
    }
}
```

## Getting the Seed Value

Sometimes it is necessary to get the seed value that was used to generate the data. One such example
is for reproducing failed tests. If you are using JUnit, the seed value is reported automatically
using the `InstancioExtension` (see [JUnit Framework Integration](#junit-framework-integration)).
If you are using JUnit 4, TestNG, or Instancio standalone, the seed value can be obtained by calling
the `asResult()` method of the builder API. This returns a `Result` containing the created object
and the seed value that was used to populate its values.


``` java linenums="1" title="Example of using asResult()"
Result<Person> result = Instancio.of(Person.class).asResult();
Person person = result.get();
long seed = result.getSeed(); // seed value that was used for populating the person
// snip...
```

In addition, seed values can be logged by setting the following class to `TRACE`:

```
org.instancio.support.Seeds
```

This will create a log message for every generated root object created via the API:

```
Generating org.example.Pojo with seed 1473150975436346185 (seed source: random seed)
```

# JUnit Framework Integration

Instancio supports the JUnit framework through the {{InstancioExtension}}, which provides several useful features:

- Injection of fields and method parameters using the `@Given` annotation
- Injection of custom settings using the `@WithSettings` annotation
- Support for reproducing failed tests using the `@Seed` annotation
- Support for running tests [concurrently](https://docs.junit.org/current/writing-tests/parallel-execution.html)

## `@Given` Injection

The {{Given}} annotation can be used to inject generated values into fields and method parameters:

```java linenums="1" hl_lines="4 5"
@ExtendWith(InstancioExtension.class)
class ExampleTest {

    @Given
    private Person person;

    @Test
    void example() {
        System.out.println(person);
        // Sample output:
        // Person[firstName=BVERADS, lastName=UYBQNZ]
    }
}
```

Under the hood, the extension will execute `Instancio.create(Person.class)` and inject
the result into the annotated field.

The `@Given` annotation can also be used to add parameters to `@Test` methods:

```java linenums="1"
@Test
void example(@Given String string, @Given List<Integer> numbers) {
    // ...
}
```

Additionally, the `@Given` annotation can supplement `@ParameterizedTest` methods
with additional arguments. In the following example, the `value` parameter is provided
by the `@ValueSource`, while the `number` is provided by Instancio:

```java linenums="1"
@ValueSource(strings = {"foo", "bar"})
@ParameterizedTest
void example(String value, @Given Integer number) {
    // Sample output:
    // [1] value=foo, number=167
    // [2] value=bar, number=9873
}
```

Moreover, the `@Given` annotation supports injecting `Supplier` and `Stream` objects:

```java linenums="1"
@Test
void withSupplier(@Given Supplier<Integer> supplier) {
    // Sample output:
    Integer i1 = supplier.get(); // 3463
    Integer i2 = supplier.get(); // 935
}

@Test
void withStream(@Given Stream<Integer> stream) {
    List<Integer> list = stream.limit(3).toList();
    // Sample output: [250, 7044, 3256]
}
```

### Inherited `@Given` Fields

Fields annotated with `@Given` are not confined to the class that declares them.
They are also picked up from superclasses and implemented interfaces of the test class,
which allows a common set of generated inputs to be shared by extending a base test class:

``` java linenums="1" title="Inheriting @Given fields" hl_lines="3 10"
abstract class BaseTest {

    @Given
    protected Person person;
}

@ExtendWith(InstancioExtension.class)
class ExampleTest extends BaseTest {

    @Given
    private String value;

    @Test
    void example() {
        // both 'person' and 'value' are populated
    }
}
```

!!! note ""
    Prior to version `6.0.0`, only fields declared by the test class itself were populated.
    A `@Given` field declared by a supertype was silently ignored.

### Using Custom `GivenProvider`

The `@Given` annotation can accept one or more `GivenProvider` classes
to provide customised values. The `GivenProvider` interface is defined as follows:

```java linenums="1"
public interface GivenProvider {
    Object provide(ElementContext context);
}
```

The `ElementContext` class provides information about the annotated element
(`java.lang.reflect.Field` or `java.lang.reflect.Parameter`) as well as an instance
of `Random` for generating reproducible random values.

For example, to generate a product code consisting of 3 letters followed by 5 digits (e.g. `ABC12345`):

```java linenums="1"
class ProductCodeProvider implements GivenProvider {
    @Override
    public Object provide(ElementContext context) {
        Random random = context.random();
        return random.upperCaseAlphabetic(3) + random.digits(5);
    }
}
```

You can use this class with the `@Given` annotation to generate product codes:

```java linenums="1"
@Test
void example(@Given(ProductCodeProvider.class) String productCode) {
    // ...
}
```

If a provider is widely used across many tests, consider defining a custom annotation:

```java linenums="1" hl_lines="3 4"
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Given(ProductCodeProvider.class)
@interface GivenProductCode {
}
```

Sample usage:

```java linenums="1"
@Test
void example(@GivenProductCode String productCode) {
    // ...
}
```

!!! note "Using multiple providers"
    When multiple providers are specified, e.g. `@Given({Provider1.class, Provider2.class})`
    Instancio will choose providers randomly from the specified classes.

Since `@Given` is repeatable, the providers may also be listed as separate
declarations. The following two are equivalent:

``` java linenums="1"
@Given({Provider1.class, Provider2.class})
private String value;
```

``` java linenums="1"
@Given(Provider1.class)
@Given(Provider2.class)
private String value;
```

Providers are gathered from every `@Given` that applies to an element, including those
contributed by a custom annotation as shown above. They form a single set of candidates
from which one is selected at random each time a value is generated, and are never
applied together.

!!! info "Experimental API `@since 6.0.0`"
    Repeating the `@Given` annotation.


## Settings Injection

The `InstancioExtension` also adds support for injecting {{Settings}} into a test class.
The injected settings will be used by every test method within the class.
This can be done using the {{WithSettings}} annotation.

``` java linenums="1" title="Injecting Settings into a test class" hl_lines="4 10"
@ExtendWith(InstancioExtension.class)
class ExampleTest {

    @WithSettings
    private final Settings settings = Settings.create()
        .set(Keys.COLLECTION_MIN_SIZE, 10);

    @Test
    void example() {
        Person person = Instancio.create(Person.class);

        assertThat(person.getPhoneNumbers())
            .hasSizeGreaterThanOrEqualTo(10);
    }
}
```
!!! attention ""
    <lnum>4</lnum> Inject custom settings to be used by every test method within the class.<br/>
    <lnum>10</lnum> Every object will be created using the injected settings.

!!! warning "There can be only one field annotated `@WithSettings` per class."

Instancio also supports overriding the injected settings using the `withSettings` method as shown below.
The settings provided via the method take precedence over the injected settings (see [Settings Precedence](#settings-precedence) for further information).

``` java linenums="1" title="Overriding injecting Settings" hl_lines="11"
@ExtendWith(InstancioExtension.class)
class ExampleTest {

    @WithSettings
    private final Settings settings = Settings.create()
        .set(Keys.COLLECTION_MIN_SIZE, 10);

    @Test
    void overrideInjectedSettings() {
        Person person = Instancio.of(Person.class)
            .withSettings(Settings.create()
                .set(Keys.COLLECTION_MAX_SIZE, 3))
            .create();

        assertThat(person.getPhoneNumbers())
            .as("Injected settings can be overridden")
            .hasSizeLessThanOrEqualTo(3);
    }
}
```
!!! attention ""
    <lnum>11</lnum> Settings passed to the builder method take precedence over the injected settings.

Instancio supports `@WithSettings` placed on static and non-static fields,
including in test classes that contain `@ParameterizedTest` methods.

!!! note ""
    Prior to version `6.0.0`, a test class containing a `@ParameterizedTest` method
    required the `@WithSettings` field to be static. This restriction no longer applies.

### Inherited and Nested Settings

Injected settings are not confined to the class that declares them.
Settings are also picked up from:

- superclasses and implemented interfaces of the test class
- enclosing classes, when using `@Nested` test classes

Where more than one `@WithSettings` field applies, the settings are *merged* rather than replaced.
Each declaration overrides only the keys it sets explicitly, and inherits the rest.
This makes it possible to share a common baseline of settings and refine it per test class.

``` java linenums="1" title="Inheriting and overriding Settings" hl_lines="3 12"
abstract class BaseTest {

    @WithSettings
    protected final Settings settings = Settings.create()
        .set(Keys.STRING_MIN_LENGTH, 3)
        .set(Keys.STRING_MAX_LENGTH, 20);
}

@ExtendWith(InstancioExtension.class)
class ExampleTest extends BaseTest {

    @WithSettings
    private final Settings settings = Settings.create()
        .set(Keys.STRING_MIN_LENGTH, 10);

    @Test
    void example() {
        // STRING_MIN_LENGTH = 10 (overridden)
        // STRING_MAX_LENGTH = 20 (inherited)
    }
}
```
!!! attention ""
    <lnum>3</lnum> The baseline settings declared by the base class.<br/>
    <lnum>12</lnum> Only `STRING_MIN_LENGTH` is overridden; `STRING_MAX_LENGTH` is inherited.

The same applies to `@Nested` test classes, where the inner class settings
are overlaid on top of the outer class settings.

When both mechanisms are combined, settings are applied from the outermost enclosing
class down to the test class itself, and within each class from its supertypes down to
the class itself. In short, **the closer a declaration is to the test class being
executed, the higher its precedence**.

!!! note ""
    Prior to version `6.0.0`, settings were resolved from the test class alone.
    Settings declared by supertypes and enclosing classes were ignored.

## Reproducing Failed Tests

Since using Instancio in your tests runs your code against different inputs on each execution,
the ability to reproduce failed tests with previously generated data becomes essential.
Instancio supports this by reporting the seed value of a failed test in the failure message.

### Data Guarantees

The library guarantees that identical data is generated for a given seed **and** version of the library.
This applies to all APIs except those marked with the `@NonDeterministic` annotation.
An example of non-deterministic APIs are the `past()` and `future()` methods for generating temporal types.
These methods depend on the current date as a reference point, which changes over time. Consequently,
the same seed value might produce different results at different times.

Hard-coding generated values in assertions is also highly discouraged to avoid breaking changes.
For example, the following test suffers from tight coupling with the random number generator implementation
and may break when upgrading to a newer version of Instancio.

```java linenums="1" hl_lines="5-7"
Person person = Instancio.of(Person.class)
    .withSeed(1234)
    .create();

// Not recommended!
assertThat(person.getName()).isEqualTo("VEONRGF");
assertThat(person.getPhoneNumbers()).hasSize(3);
```

### Seed Lifecycle in a JUnit Test

Instancio initialises a seed value before each test method.
This seed value is used for creating all objects during the test method's execution
unless another seed is specified explicitly using the {{withSeed}} method.

``` java linenums="1" title="Seed Lifecycle in a JUnit Test" hl_lines="5 7 10 13 15"
@ExtendWith(InstancioExtension.class)
class ExampleTest {

    @Test
    void example() {

        Person person1 = Instancio.create(Person.class);

        Person person2 = Instancio.of(Person.class)
            .withSeed(123)
            .create();

        Person person3 = Instancio.create(Person.class);

    }
}
```
!!! attention ""
    <lnum>5</lnum> Instancio initialises a random seed value, for example, `8276`.<br/>
    <lnum>7</lnum> Uses seed value `8276`.<br/>
    <lnum>10</lnum> Uses the supplied seed value `123`.<br/>
    <lnum>13</lnum> Uses seed value `8276`.<br/>
    <lnum>15</lnum> Seed value `8276` goes out of scope.

Even though `person1` and `person3` are created using the same seed value of `8276`,
they are actually distinct objects, each containing different values. This is because
the same instance of the random number generator is used throughout the test method.

It should be noted that if the test fails, only the seed generated internally is reported
(`8276` in the above example). Seeds specified via `withSeed()` or `Settings` are not reported
since the value is already known.


### Test Failure Reporting

When a test method fails, Instancio adds an entry to the JUnit context containing the seed value.
(See also [Debugging](#debugging) for logging options.)
Using the following failing test as an example:

``` java linenums="1" title="Test failure example"
@Test
void verifyShippingAddress() {
    Person person = Instancio.create(Person.class);

    // Some method under test
    Address address = shippingService.getShippingAddress(person);

    // A failing assertion
    assertThat(address).isEqualTo(person.getAddress());
}
```

Once all tests have been executed, Instancio will report the seeds of all failed tests as a summary:

```
3 tests failed. A failure can be reproduced by annotating the test method with @Seed:

  @Seed(8532L) ShippingServiceTest.verifyShippingAddress (seed source: random seed)
  @Seed(4821L) OrderServiceTest.verifyOrderTotal (seed source: random seed)
  @Seed(1907L) InvoiceServiceTest.verifyInvoice (seed source: @Seed)
```

The summary is logged under the `org.instancio.log.test.failure.seed` category (see [Debugging](#debugging)).
In addition, the seed of each failed test is published as a JUnit report entry,
which is displayed by IDEs and included in XML test reports:

```
Test method 'verifyShippingAddress' failed with seed: 8532 (seed source: random seed)
```

The _seed source_ indicates whether the Instancio extension generated a random seed
or used a seed provided by the user. The possible seed sources are listed below
(see also [Specifying seed value](#specifying-seed-value)):

- seed specified via `Settings` annotated with `@WithSettings`
- seed specified using the `@Seed` annotation
- [global seed](#global-seed), reported as where it was set: `instancio.properties`, the path of the file
  specified by `instancio.config.file`, `-Dinstancio.seed`, or the name of the environment variable
- random seed (default behaviour when an explicit seed is not specified)

!!! warning "Seeds specified using {{withSeed}} or {{withSettings}} methods are not reported by the Instancio extension."

The failed test can be reproduced by using the reported seed.
This can be done by placing the {{Seed}} annotation on the test method:

``` java linenums="1" title="Reproducing a failed test" hl_lines="2"
@Test
@Seed(8532)
void verifyShippingAddress() {
    // snip ... same test code as above
}
```
!!! attention ""
    <lnum>2</lnum> Specifying the seed will reproduce previously generated values.

With the `@Seed` annotation in place, the data becomes effectively static.
This allows the root cause to be established and fixed.
Once the test is passing, the `@Seed` annotation can be removed so that new data will be generated on each subsequent test run.

---

## Extensions

- [Instancio Kotlin](kotlin.md)
- [Instancio Protobuf](protobuf.md)

---

# Appendix

## Default String Conversion

| Type             | Conversion Function     | Sample Input                             |
|------------------|-------------------------|------------------------------------------|
| `String`         | `Function.identity()`   | -                                        |
| `Enum`           | `Enum::valueOf`         | -                                        |
| `Character`      | `s -> s.charAt(0)`      | `"Example"` -&gt; `'E'`                  |
| `Boolean`        | `Boolean::valueOf`      | `"true"` or `"false"`                    |
| `Integer`        | `Integer::valueOf`      | `"123"`                                  |
| `Long`           | `Long::valueOf`         | `"123"`                                  |
| `Byte`           | `Byte::valueOf`         | `"123"`                                  |
| `Short`          | `Short::valueOf`        | `"123"`                                  |
| `Float`          | `Float::valueOf`        | `"123.5"`                                |
| `Double`         | `Double::valueOf`       | `"123.5"`                                |
| `BigInteger`     | `BigInteger::new`       | `"123"`                                  |
| `BigDecimal`     | `BigDecimal::new`       | `"123.5"`                                |
| `Instant`        | `Instant::parse`        | `"2071-10-04T08:48:21.499609989Z"`       |
| `LocalTime`      | `LocalTime::parse`      | `"06:50:07.871441943"`                   |
| `LocalDate`      | `LocalDate::parse`      | `"2048-12-24"`                           |
| `LocalDateTime`  | `LocalDateTime::parse`  | `"2036-03-19T19:18:52.725994144"`        |
| `OffsetTime`     | `OffsetTime::parse`     | `"18:16:16.814320739Z"`                  |
| `OffsetDateTime` | `OffsetDateTime::parse` | `"1975-12-04T07:34:43.807103492Z"`       |
| `ZonedDateTime`  | `ZonedDateTime::parse`  | `"2003-07-23T23:16:10.568513867Z"`       |
| `YearMonth`      | `YearMonth::parse`      | `"2045-05"`                              |
| `Year`           | `Year::parse`           | `"1991"`                                 |
| `UUID`           | `UUID::fromString`      | `"5d418896-acf5-439e-902d-86a6c6fca4ae"` |

## Built-in Generators

Instancio generators are available through two APIs. The first is the [`generate()`](#using-generate)
method that can be used to customise values within an object:

```java
Person person = Instancio.of(Person.class)
    .generate(field(Person::getDateOfBirth), gen -> gen.temporal().localDate().past())
    .create();
```

The second is the [`Instancio.gen()`](#creating-simple-values) method
which can be used to generate a standalone value or a collection of values:

```java
LocalDate pastDate = Instancio.gen().temporal().localDate().past().get();
List<LocalDate> pastDates = Instancio.gen().temporal().localDate().past().list(5);
```

Most of the built-in generators are exposed via both APIs, however there are some
that are only exposed through one of them.


!!! tip
    See the <a href="{{javadoc_base_core}}/generator/specs/package-summary.html" target="_blank">
    `org.instancio.generator.specs` package Javadocs</a> for methods offered by the built-in generators below.

<pre>
<code>
Generators
│
├── {{ spec("booleans()") }}
├── {{ spec("chars()") }}
├── {{ spec("bytes()") }}
├── {{ spec("shorts()") }}
├── {{ spec("ints()") }}
├── {{ spec("longs()") }}
├── {{ spec("floats()") }}
├── {{ spec("doubles()") }}
├── {{ spec("string()") }}
│
├── {{ spec("array()") }}
├── {{ spec("collection()") }}
├── {{ spec("map()") }}
├── {{ spec("emit()") }}
├── {{ spec("enumOf(Class&lt;E&gt;)") }}
├── {{ spec("enumSet(Class&lt;E&gt;)") }}
│
├── {{ spec("hash()") }}
├── {{ spec("intervalStarting(T)") }}
├── {{ spec("oneOf(Collection&lt;T&gt;)") }}
├── {{ spec("oneOf(T...)") }}
├── {{ spec("optional()") }}
├── {{ spec("shuffle(T...)") }}
├── {{ spec("shuffle(Collection&lt;T&gt;)") }}
│
├── atomic()
│   ├── {{ spec("atomicInteger()") }}
│   └── {{ spec("atomicLong()") }}
│
├── checksum()
│   ├── {{ spec("luhn()") }}
│   ├── {{ spec("mod10()") }}
│   └── {{ spec("mod11()") }}
│
├── finance()
│   ├── {{ spec("creditCard()") }}
│   └── {{ spec("currency()") }}
│
├── id()
│   ├── {{ spec("ean()") }}
│   ├── {{ spec("isbn()") }}
│   ├── bra()
│   │   ├── {{ spec("cpf()") }}
│   │   ├── {{ spec("cnpj()") }}
│   │   └── {{ spec("tituloEleitoral()") }}
│   ├── can()
│   │   └── {{ spec("sin()") }}
│   ├── pol()
│   │   ├── {{ spec("nip()") }}
│   │   ├── {{ spec("pesel()") }}
│   │   └── {{ spec("regon()") }}
│   ├── rus()
│   │   └── {{ spec("inn()") }}
│   └── usa()
│       └── {{ spec("ssn()") }}
│
├── io()
│   └── {{ spec("file()") }}
│
├── math()
│   ├── {{ spec("bigInteger()") }}
│   └── {{ spec("bigDecimal()") }}
│
├── net()
│   ├── {{ spec("email()") }}
│   ├── {{ spec("ip4()") }}
│   ├── {{ spec("uri()") }}
│   └── {{ spec("url()") }}
│
├── nio()
│   └── {{ spec("path()") }}
│
├── spatial()
│   └── {{ spec("coordinate()") }}
│
├── temporal()
│   ├── {{ spec("calendar()") }}
│   ├── {{ spec("date()") }}
│   ├── {{ spec("duration()") }}
│   ├── {{ spec("instant()") }}
│   ├── {{ spec("localDate()") }}
│   ├── {{ spec("localDateTime()") }}
│   ├── {{ spec("localTime()") }}
│   ├── {{ spec("offsetDateTime()") }}
│   ├── {{ spec("offsetTime()") }}
│   ├── {{ spec("period()") }}
│   ├── {{ spec("sqlDate()") }}
│   ├── {{ spec("timestamp()") }}
│   ├── {{ spec("year()") }}
│   ├── {{ spec("yearMonth()") }}
│   └── {{ spec("zonedDateTime()") }}
│
└── text()
    ├── {{ spec("csv()") }}
    ├── {{ spec("loremIpsum()") }}
    ├── {{ spec("pattern(String)") }}
    ├── {{ spec("uuid()") }}
    ├── {{ spec("word()") }}
    └── {{ spec("wordTemplate(String)") }}
</code>
</pre>

!!! info "The `io().file()` and `nio().path()` generators can save files on the filesystem."

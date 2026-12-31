# software_eng

Mini Java projects for practicing SOLID principles and design patterns.

Each project lives in its own folder.


///////////////////////////// **SOLID PRINCIPLES** /////////////////////

**Single Responsibility**:
A class should have only one reason to change. It is bad practice to write a class that is responsible for multiple different functions.
Each Dev can work on a feature without affecting what the other dev might be working on.

**Open/Closed**:
Code should be open to extension but closed to modification.

**Liskov Substitution**
A child class should be able to do everything the parent class can do.
The child class should be able to substitute its parent class without breaking the program.
A child class must also keep the promises its parent makes: accept the same inputs, return the kind of result callers expect, and not throw unexpected errors.

**Interface Segragation**
If you write a bulky interface with a lot of methods, you also have to implement all those methods wherever they are used, even if the client does not have to use these methods.
Rather implement specific interfaces which will service specific clients.

**Dependency Inversion**
High level modules should not depend on low level modules. They should all depend on an abstraction.

//////////////////////////// **SOME TERMS** ///////////////////////////

**Cohesion**
This is how closely related (focused) the responsibilities of a module are. High cohesion is good.
Example: A login module which only focuses on user authentication.

**Coupling**
This is the degree of dependency between different modules. High/Tight coupling is bad.
One thing changes and a lot of parts are affected.

**Polymorphism**
The ability of an object or method to take many forms.
Example: A method or an interface behaves differently depending on the object using it.

**Interface**
An interface defines the set of methods to be implemented by a class.

**Abstract Class**
An abstract class provides a common foundation for subclasses. It can contain abstract and concrete methods. 
Example: Abstract class Animal with subclasses Dog and Cat.

**Interface vs Abstract class**
Abstract classes (inheritance) are useful when subclasses are closely related, and share the same needs/functionality.

An interface is useful when dissimilar classes share the same functionality.
Most programming languages allow a class to only inherit from a single abstract class, while the same class can implement multiple interfaces. This is because an interface encapsulates a single behaviour.

A virtual method: may* be implemented.
An abstract method must* be implemented by the class inheriting the abstract class.

**FDD**
Fear Driven Development

**TDD**
Test Driven Development

/////////////////////////// **DESIGN PATTERNS** /////////////////////

CREATIONAL PATTERNS

-**Factory**: The object creation is not exposed to the client

-**Factory method**: Defines an interface for creating objects, and allows subclasses to decide which concrete objects to create.

-**Abstract Factory**: Provides an interface for creating families of objects without specifying their concrete classes

-**Singleton**: This pattern ensures that only one object of the class exists throughout the application

-**Builder**: This pattern helps us create complex objects easily, by keeping the object creation process flexible, readable and maintainable.

-**Prototype**: Create new objects by copying existing objects.

STRUCTURAL PATTERNS

-**Adapter**: Allows two incompatible systems or interfaces to work together.

-**Decorator**: Allows us to add new features or behaviour to an object dynamically.

-**Proxy**: Provides a representative object (placeholder) for another object.
We have virtual (delay creation of heavy object until actually needed), protection (controls access), and remote (provides local version of a class that exists remotely) proxies.

BEHAVIOURAL PATTERNS

-**Observer**: Multiple objects (observers) are notified whenever there is a change on another object.

-**Strategy**: You swap an algorithm without changing the code that uses it.

-**Chain of Responsibility**: If object 1 cannot deliver the solution, escalate to object 2, then 3, ..., then object n, until the solution is delivered.



"""Reference types in the admitted ASCII JVMS 4.7.9.1 signature grammar."""

import re


IDENTIFIER = re.compile(r"[A-Za-z0-9_$]+")
PRIMITIVES = frozenset("BCDFIJSZ")
MAX_SIGNATURE_LENGTH = 65535  # CONSTANT_Utf8 length field
MAX_TYPE_DEPTH = 64  # refuse signatures beyond this audit dialect's recursion bound


def signature_types(text, context):
    """Return binary class names in a complete class, field or method signature."""
    return Signature(text).parse(context)


class Signature:
    def __init__(self, text):
        if not 0 < len(text) <= MAX_SIGNATURE_LENGTH:
            raise ValueError("invalid generic signature length")
        self.text = text
        self.offset = 0
        self.types = set()

    def peek(self):
        return self.text[self.offset:self.offset + 1]

    def accept(self, token):
        if self.peek() != token:
            return False
        self.offset += 1
        return True

    def expect(self, token):
        if not self.accept(token):
            self.invalid(repr(token))

    def invalid(self, expected):
        raise ValueError(f"malformed generic signature at {self.offset}: expected {expected}")

    def identifier(self):
        name = IDENTIFIER.match(self.text, self.offset)
        if name is None:
            self.invalid("identifier")
        self.offset = name.end()
        return name[0]

    def type_arguments(self, depth):
        if not self.accept("<"):
            return
        while True:
            if not self.accept("*"):
                if self.peek() in ("+", "-"):
                    self.offset += 1
                self.reference_type(depth + 1)
            if self.accept(">"):
                return

    def class_type(self, depth):
        self.expect("L")
        name = self.identifier()
        while self.accept("/"):
            name += "/" + self.identifier()
        self.type_arguments(depth)
        while self.accept("."):
            name += "$" + self.identifier()
            self.type_arguments(depth)
        self.expect(";")
        self.types.add(name)

    def type_variable(self):
        self.expect("T")
        self.identifier()
        self.expect(";")

    def reference_type(self, depth=0):
        if depth > MAX_TYPE_DEPTH:
            raise ValueError("excessive generic signature nesting")
        token = self.peek()
        if token == "L":
            self.class_type(depth)
        elif token == "T":
            self.type_variable()
        elif self.accept("["):
            self.java_type(depth + 1)
        else:
            self.invalid("reference type")

    def java_type(self, depth=0):
        if self.peek() in PRIMITIVES:
            self.offset += 1
        else:
            self.reference_type(depth)

    def type_parameters(self):
        if not self.accept("<"):
            return
        parameters = set()
        while True:
            name = self.identifier()
            if name in parameters:
                self.invalid("distinct type parameter")
            parameters.add(name)
            self.expect(":")
            next_parameter = IDENTIFIER.match(self.text, self.offset)
            if self.peek() in ("L", "T", "[") and not (
                    next_parameter and self.text[next_parameter.end():next_parameter.end() + 1] == ":"):
                self.reference_type()
            while self.accept(":"):
                self.reference_type()
            if self.accept(">"):
                return

    def parse(self, context):
        if context == "field":
            self.reference_type()
        elif context == "class":
            self.type_parameters()
            self.class_type(0)
            while self.peek() == "L":
                self.class_type(0)
        elif context == "method":
            self.type_parameters()
            self.expect("(")
            while not self.accept(")"):
                self.java_type()
            if not self.accept("V"):
                self.java_type()
            while self.accept("^"):
                if self.peek() == "T":
                    self.type_variable()
                else:
                    self.class_type(0)
        else:
            self.invalid("signature context")
        if self.peek():
            self.invalid("end of signature")
        return self.types

"""Differential oracle for the exact engine, independent of the Kotlin sources.

Expressions are random derivations of grammar P03-EBNF-1. Precedence and associativity come
from Python's own parser (``ast``; nothing is executed) and arithmetic from
``fractions.Fraction``. Every generated row is kept.

Run from the repository root:

    python math/engine-exact/src/test/python/generate_fraction_vectors.py

It rewrites the committed vector file and prints the two hashes the Kotlin tests pin.
"""

import ast
import hashlib
import pathlib
import re
from fractions import Fraction

SEED = 0x5EED
VECTORS = 120
MAX_DEPTH = 3
PROPERTY_TRIPLES = 10
MASK_48 = (1 << 48) - 1
MASK_64 = (1 << 64) - 1
OUTPUT = pathlib.Path(__file__).parents[1] / "resources" / "differential" / "python-fraction-vectors.tsv"


class JavaRandom:
    """The linear congruential generator documented for java.util.Random."""

    def __init__(self, seed):
        self.state = (seed ^ 0x5DEECE66D) & MASK_48

    def _next(self, bits):
        self.state = (self.state * 0x5DEECE66D + 0xB) & MASK_48
        value = self.state >> (48 - bits)
        return value - (1 << 32) if value >= 1 << 31 else value

    def next_long(self):
        value = ((self._next(32) << 32) + self._next(32)) & MASK_64
        return value - (1 << 64) if value >= 1 << 63 else value

    def next_int(self, bound):
        sample = self._next(31)
        if bound & (bound - 1) == 0:
            return (bound * sample) >> 31
        while True:
            result = sample % bound
            if sample - result + (bound - 1) < 1 << 31:
                return result
            sample = self._next(31)


def chain(rng, depth, operators, operand):
    parts = [operand(rng, depth)]
    for _ in range(rng.next_int(3)):
        parts.append(operators[rng.next_int(2)])
        parts.append(operand(rng, depth))
    return "".join(parts)


def expression(rng, depth):
    return chain(rng, depth, "+-", term)


def term(rng, depth):
    return chain(rng, depth, "*/", unary)


def unary(rng, depth):
    if rng.next_int(5) == 0:
        return "+-"[rng.next_int(2)] + unary(rng, depth)
    base = atom(rng, depth)
    if rng.next_int(4) == 0:
        return base + "^" + exponent(rng)
    return base


def exponent(rng):
    sign = "-" if rng.next_int(3) == 0 else ""
    if rng.next_int(6) == 0:
        return f"{sign}{rng.next_int(3)}^{rng.next_int(3)}"
    return sign + str(rng.next_int(5))


def atom(rng, depth):
    if depth > 0 and rng.next_int(4) == 0:
        return "(" + expression(rng, depth - 1) + ")"
    if rng.next_int(4) == 0:
        return f"{rng.next_int(100)}.{rng.next_int(100):02d}"
    return str(rng.next_int(10) if rng.next_int(2) == 0 else rng.next_int(1000))


class Undefined(Exception):
    pass


def value_of(node, literals):
    if isinstance(node, ast.Name):
        return literals[node.id]
    if isinstance(node, ast.UnaryOp):
        operand = value_of(node.operand, literals)
        return operand if isinstance(node.op, ast.UAdd) else -operand
    left = value_of(node.left, literals)
    right = value_of(node.right, literals)
    if isinstance(node.op, ast.Add):
        return left + right
    if isinstance(node.op, ast.Sub):
        return left - right
    if isinstance(node.op, ast.Mult):
        return left * right
    if isinstance(node.op, ast.Div):
        if right == 0:
            raise Undefined
        return left / right
    if right.denominator != 1:
        raise ValueError("the generator only writes integer exponents")
    if left == 0 and right <= 0:
        raise Undefined
    return left ** right.numerator


def evaluate(source):
    literals = {}

    def name(match):
        key = f"L{len(literals)}"
        literals[key] = Fraction(match.group())
        return key

    renamed = re.sub(r"\d+(?:\.\d+)?", name, source).replace("^", "**")
    return value_of(ast.parse(renamed, mode="eval").body, literals)


def vector_rows():
    rng = JavaRandom(SEED)
    for _ in range(VECTORS):
        source = expression(rng, MAX_DEPTH)
        try:
            result = evaluate(source)
            yield f"{source}\t{result.numerator}/{result.denominator}\n"
        except Undefined:
            yield f"{source}\tUNDEFINED\n"


def property_triples():
    """Mirrors the call sequence documented on PropertyVectors.generated()."""
    rng = JavaRandom(SEED)
    for _ in range(PROPERTY_TRIPLES):
        fractions = []
        for _ in range(3):
            numerator = rng.next_long()
            denominator = ((rng.next_long() & MASK_64) >> 1) + 1
            fractions.append(f"{numerator}/{denominator}")
        yield " ".join(fractions) + "\n"


def main():
    rows = list(vector_rows())
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    data = "".join(rows).encode("ascii")
    OUTPUT.write_bytes(data)
    undefined = sum(row.endswith("UNDEFINED\n") for row in rows)
    print(f"rows={len(rows)} undefined={undefined} longest={max(map(len, rows))}")
    print(f"vectors sha256={hashlib.sha256(data).hexdigest()}")
    triples = "".join(property_triples()).encode("ascii")
    print(f"property triples sha256={hashlib.sha256(triples).hexdigest()}")


if __name__ == "__main__":
    main()

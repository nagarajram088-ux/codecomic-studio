export const CODE_SAMPLES = {
  'stack-demo': {
    language: 'java',
    filename: 'MahishmatiStack.java',
    code: `import java.util.Stack;

public class MahishmatiStack {
    public static void main(String[] args) {
        Stack<String> shields = new Stack<>();
        shields.push("Bronze Shield");
        shields.push("Golden Lion Shield");
        System.out.println("Peek top: " + shields.peek());
        System.out.println("Pop LIFO: " + shields.pop());
    }
}`
  },
  'java-npe': {
    language: 'java',
    filename: 'AuthService.java',
    code: `public class AuthService {
    public static void main(String[] args) {
        String role = null;
        if (role == "admin") {
            System.out.println(role.length());
        }
    }
}`
  },
  'java-compile': {
    language: 'java',
    filename: 'ScoreBoard.java',
    code: `public class ScoreBoard {
    public static void main(String[] args) {
        int bonus = 25
        String rank = bonus;
        System.out.println(rank);
    }
}`
  },
  'python-oob': {
    language: 'python',
    filename: 'leaderboard.py',
    code: `scores = [95, 88, 72]

def print_scores(items)
    for i in range(len(items) + 1):
        print(items[i])`
  },
  'js-assign': {
    language: 'javascript',
    filename: 'inventory.js',
    code: `const items = ["sword", "shield", "potion"];
for (let i = 0; i <= items.length; i++) {
  if (items[i] = "potion") {
    console.log("Found:", items[i]);
  }
}`
  },
  'cpp-zero': {
    language: 'cpp',
    filename: 'reactor.cpp',
    code: `#include <iostream>
int main() {
    int energy = 100 / 0;
    std::cout << energy << std::endl;
    return 0;
}`
  },
  'sql-null': {
    language: 'sql',
    filename: 'cleanup.sql',
    code: `SELECT id, comic_title FROM debug_comic_runs WHERE deleted_at = NULL;`
  },
  'clean-py': {
    language: 'python',
    filename: 'recursion.py',
    code: `def factorial(n):
    if n <= 1:
        return 1
    return n * factorial(n - 1)`
  }
};

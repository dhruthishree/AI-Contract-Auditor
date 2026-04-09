# AI Contract & Agreement Auditor

## Overview
This project is a Java-based prototype that analyzes legal contracts and identifies risky clauses that users often overlook. It simplifies complex legal language into understandable explanations.

The system is inspired by concepts from Natural Language Processing (NLP) and aims to improve transparency in legal agreements.

---

## Problem Statement
Most users do not read long Terms & Conditions or agreements because:
- They are too long
- They contain complex legal language
- Important risks are hidden

This leads to users unknowingly accepting harmful clauses.

---

## Solution
The AI Contract Auditor:
- Reads contract files
- Detects risky clauses (Red Flags)
- Explains them in simple English

---

## Features Implemented

### Console Version
- Reads .txt contract files
- Detects risky keywords
- Prints warnings in terminal

### GUI Version (Java Swing)
- Upload contract file using button
- Displays results in a window
- User-friendly interface

### Red Flag Detection
Detects clauses such as:
- Non-refundable payments
- No liability
- Unauthorized access
- Sudden termination

### Explanation Engine
Each detected clause is explained in simple language.

---

## How to Run

### 1. Install Java
Install Java Development Kit (JDK)

Check installation:
java -version
javac -version


### 2. Compile and Run

Console version:
javac ContractAuditor.java
java ContractAuditor


GUI version:
javac ContractAuditorGUI.java
java ContractAuditorGUI



---

## Sample Input File

Create a file named: contract.txt


Example content: 
The deposit is non-refundable.
The landlord can enter without permission.
The company is not responsible for damages.


---

## Workflow

Upload File → Extract Text → Detect Clauses → Flag Risks → Show Explanation


---

## Current Limitations
- Only supports .txt files
- Uses keyword-based detection
- Limited legal clause database
- No real AI model yet

---

## Future Improvements

### 1. PDF Support
- Add support for reading PDF contracts
- Extract text automatically

### 2. AI Integration
- Use language models for better understanding
- Detect context instead of only keywords
- Improve accuracy

### 3. Smart Clause Detection
- Identify sections such as liability, termination, and payment
- Use NLP techniques

### 4. Advanced UI
- Split screen view
- Highlight risky text
- Interactive explanations

### 5. Report Generation
- Export analysis as PDF
- Provide summary of risks

---

## Tech Stack
- Java
- Java Swing (GUI)
- File Handling
- Basic NLP logic

---

## Project Status

| Feature | Status |
|--------|--------|
| File Reading | Completed |
| Red Flag Detection | Completed |
| GUI Interface | Completed |
| PDF Support | Planned |
| AI Integration | Planned |

---

## Conclusion
This project demonstrates how AI-inspired techniques can be used to simplify legal documents and help users identify hidden risks. It serves as a foundation for building a full AI-powered legal assistant.

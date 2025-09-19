import java.io.*;
import java.util.*;

class Token {
	private String codigo;
	private String atributo;

	public Token(String codigo, String atributo) {
		this.codigo = codigo;
		this.atributo = atributo;
	}

	public String getCodigo() {
		return codigo;
	}

	public String getAtributo() {
		return atributo;
	}

	@Override
	public String toString() {
		return "<" + codigo + ", " + atributo + ">";
	}
}

// Clase para el Analizador Léxico
class Lexer {
	private BufferedReader reader;
	private int currentChar;
	private int lineNumber = 1; // Para rastrear el número de línea
	private SymbolTable ts;
	private SymbolTable tsg;
	private SymbolTable tsl = null;
	private PrintWriter tokenWriter; // Para escribir tokens en un archivo
	private boolean zona_decl = false;
	
	
	private String[] reservedWords = { "while", "if", "function", "return", "true", "false", "output", "input", "var",
			"int", "boolean", "string", "void" };

	// Constructor
	public Lexer(String filename, SymbolTable tsg, String outputFile) throws IOException {
		reader = new BufferedReader(new FileReader(filename));
		this.tsg = tsg;
		ts = tsg;
		tokenWriter = new PrintWriter(new FileWriter(outputFile));
		advance();
	}

	public void setDecl(boolean b){
		zona_decl = b;
	}
	public boolean getDecl(){
		return zona_decl;
	}
	// Avanzar al siguiente carácter
	private void advance() throws IOException {
		currentChar = reader.read();
	}

	// Leer el siguiente token
	public Token nextToken() throws IOException {
		/*if (currentChar == -1){
			return writeToken("EOF", "");
		}
		*/
		Token token = null;
		while (currentChar != -1) { // -1 es EOF (fin del archivo)
			if(Character.isWhitespace(currentChar)) {
				if (currentChar == '\n')
					lineNumber++; // Salto de línea
				advance();
				continue;
			}

			else if (Character.isLetter(currentChar)) { // Identificadores y palabras reservadas
				StringBuilder buffer = new StringBuilder();
				while (Character.isLetterOrDigit(currentChar) || currentChar == '_') {
					buffer.append((char) currentChar);
					advance();
				}
				String lexema = buffer.toString();
				if (isReservedWord(lexema)) {
					token = writeToken(getReservedWordToken(lexema), ""); // Atributo es "-"
				} else {
					//int symbolIndex = ts.addSymbol(lexeme);
					int p;
					if(zona_decl){
						p = ts.addSymbol(lexema);
					}
					else {
						p = ts.buscaTS(lexema);
						if(p == 0 && ts == tsl)
							p = tsg.buscaTS(lexema);
						if(p == 0)
							p = tsg.addSymbol(lexema);
					}
					/*
					if(ts == tsg) {
						p = ts.addSymbol(lexema);
					}
					else{
						p = ts.buscaTS(lexema);
						if(p == -1)
							p = tsg.buscaTS(lexema);
						if(p == -1)
							p = ts.addSymbol(lexema);
					}
					*/
					token = writeToken("ID", String.valueOf(p));
				}
				break;
			}

			else if (Character.isDigit(currentChar)) {
				StringBuilder buffer = new StringBuilder();
				while (Character.isDigit(currentChar)) {
					buffer.append((char) currentChar);
					advance();
				}
				if (Integer.parseInt(buffer.toString()) > 32767) {
					reportError("Longitud del entero excedida");
				} else {
					token = writeToken("NUM", buffer.toString());
				}
				break;
			}

			else if (currentChar == '"') { // Cadena con comillas dobles
				advance();
				StringBuilder buffer = new StringBuilder();
				while (currentChar != '"' && currentChar != -1) {
					buffer.append((char) currentChar);
					advance();
				}
				if (currentChar == '"') {
					if (buffer.length() > 64) {
						reportError("Longitud de la cadena excedida");
						advance();
					} else {
						advance();
						token = writeToken("CAD", '"' + buffer.toString() + '"');
					}
				} else {
					reportError("Cadena no cerrada");
				}
				break;
			}

			if (currentChar == '/') { // Comentarios o operador división
				advance();
				if (currentChar == '*') { // Comentario de bloque
					advance();
					while (currentChar != -1) {
						if (currentChar == '*') {
							advance();
							if (currentChar == '/') {
								advance();
								continue;
							}
						} else {
							advance();
						}
					}
					if (currentChar == -1) {
						reportError("Comentario no cerrado");
					}
					continue;
				} else {
					token = writeToken("DIV", "");
					break;
				}
			}

			// Operadores de asignación con operación y otros
			if (currentChar == '*') {
				advance();
				if (currentChar == '=') {
					advance();
					token = writeToken("ASMULT", "");
				}
				break;
			}

			// Detectar el símbolo '=' como 'Asig' y asignación con operación
			if (currentChar == '=') {
				advance();
				if (currentChar == '=') { // Para evitar conflictos con operadores == (igualdad)
					advance();
					token = writeToken("IGUALDAD", "");
				} else {
					//advance();
					token = writeToken("ASIG", ""); // Token para '='
				}
				break;
			}

			// Otros símbolos
			switch (currentChar) {
			case '+':
				advance();
				 return writeToken("SUMA", ""); // Token para (
			case '<':
				advance();
				return writeToken("MENOR", ""); // Token para (
			case '!':
				advance();
				return writeToken("NEGAC", ""); // Token para (
			case ',':
				advance();
				return writeToken("COMA", ""); // Token para (
			case ';':
				advance();
				return writeToken("PYC", ""); // Token para (
			case '(':
				advance();
				return writeToken("PARENTESIS", "1"); // Token para (
			case ')':
				advance();
				return writeToken("PARENTESIS", "2"); // Token para )	
			case '{':
				advance();
				return writeToken("LLAVE", "1"); // Token para {
			case '}':
				advance();
				return writeToken("LLAVE", "2"); // Token para }
			default:
				reportError("Caracter inesperado: " + (char) currentChar);
				advance();
				break;
			}
		}
		if(token == null){
			return writeToken("EOF", "");
		}
		return token;
	}
	
	
	public void establecerTSL(SymbolTable tsl){
		this.tsl = tsl;
	}
	// Devuelve el token específico para cada palabra reservada
	private String getReservedWordToken(String lexeme) {
		return lexeme.toUpperCase();
	}

	// Comprueba si el lexema es una palabra reservada
	private boolean isReservedWord(String lexeme) {
		return Arrays.asList(reservedWords).contains(lexeme);
	}

// Escribir el token en el archivo
	private Token writeToken(String codigo, String atributo) {
		Token token = new Token(codigo, atributo);
    tokenWriter.printf("<%s, %s>\n", codigo, atributo);
    tokenWriter.flush(); // Asegúrate de vaciar el buffer
    return token;
	}

  // Método para cerrar el archivo de tokens
	public void close() {
    if (tokenWriter != null) {
        tokenWriter.close();
    }
	}

	private void reportError(String message) {
		System.err.printf("Error lexico en la linea %d: %s\n", lineNumber, message);
		System.exit(1);
	}
	public int getLineNumber(){
		return this.lineNumber;
	}
	public void cambioTSL(){
		this.ts = tsl;
	}
	public void cambioTSG(){
		this.ts = tsg;
	}
}

// Clase para la Tabla de Símbolos
class SymbolTable {
	private Map<String, Symbol> symbols;
	private int symbolCounter;
	private int despl;
	private int funcCounter;
	boolean local;
	String nombre;
	
	
	
	public SymbolTable(boolean local){
		symbols = new LinkedHashMap<>();
		despl = 0;
		funcCounter = 0;
		this.local = local;
		symbolCounter = local? -1: 1;
	}

	// Clase para representar cada símbolo
	private class Symbol {
		String name;
		String tipo;
		int despl;
		int numParam;
		List<String> tipoParam = null;
		List<String> modoParam = null;
		String tipoRet = null;
		int param = 0;
		String etiqFuncion = null;
		String elementos = null;
		int tam;
		int pos;

		Symbol(String name, int pos) {
			this.name = name;
			this.pos = pos;
		}
		
		public String getName() {
        return name;
    }

    public String getTipo() {
        return tipo;
    }

    public int getDespl() {
        return despl;
    }

    public int getNumParam() {
        return numParam;
    }

    public List<String> getTipoParam() {
        return tipoParam;
    }

    public List<String> getModoParam() {
        return modoParam;
    }

    public String getTipoRet() {
        return tipoRet;
    }

    public int getParam() {
        return param;
    }

    public String getEtiqFuncion() {
        return etiqFuncion;
    }

    public String getElementos() {
        return elementos;
    }

    public int getTam() {
        return tam;
    }

    public int getPos() {
        return pos;
    }
		
		public void setTipo(String tipo){
			this.tipo = tipo;
		}
		
		public void setDespl(int despl){
			this.despl = despl;
		}
		
		public void setNumParam(int numParam){
			this.numParam = numParam;
		}
		public void setTipoParam(List<String> tipoParam){
			this.tipoParam = tipoParam;
		}
		public void setModoParam(List<String> modoPar){
			this.modoParam = modoPar;
		}
		public void setTipoRet(String tipoRet){
			this.tipoRet = tipoRet;
		}
		public void setParam(int param){
			this.param = param;
		}
		public void setEtiqFuncion(String etiqFuncion){
			this.etiqFuncion = etiqFuncion;
		}

		@Override
		public String toString() {
			String s = "* LEXEMA: '" + name + "' \n Atributos:\n";
			s += " + tipo : '" + tipo + "'\n";
			if (etiqFuncion == null) {
				s += " + despl : " + despl + "\n";
			}
			else {
				s += " + numParam : " + this.numParam + "\n";
				for(int i = 0; i < this.numParam; i++){
					s+= "\t+ TipoParam" + (i+1) + " : '" + tipoParam.get(i) + "'\n";
					s+= "\t\t+ ModoParam" + (i+1) + " : '" + modoParam.get(i) + "'\n";
				}
				s += "\t+ TipoRetorno" + " : '" + tipoRet + "'\n";
				s += " + EtiqFuncion" + " : '" + etiqFuncion + "'\n";
			}
			if(param != 0) {
				s += " + param" + " : " + param + "\n";
			}
			//s += "\n";
			return s;
		}
	}
	
	public void nombrar(String nombre) {
		this.nombre = nombre;
	}
	
	public int addSymbol(String name){
		if (!symbols.containsKey(name)) {
			symbols.put(name, new Symbol(name, symbolCounter));
			if(!local)
				symbolCounter++;
			else
				symbolCounter--;
		}
		return symbols.get(name).pos;
	}
	
	public String borrar(int pos) {
		if(local){
			String name = buscaNombre(pos);
			if (name == null)
				System.out.println("null");
			String s = symbols.remove(name).getName();
			return s;
		}
		return null;
	}
	
	public void setTipo(String name, String tipo) {
    Symbol simbolo = symbols.get(name);
    if (simbolo != null) {
        simbolo.setTipo(tipo);
    }
	}

	public void setDespl(String name, int despl) {
			Symbol simbolo = symbols.get(name);
			if (simbolo != null) {
					simbolo.setDespl(despl);
			}
	}

	public void setNumParam(String name, int numParam) {
			Symbol simbolo = symbols.get(name);
			if (simbolo != null) {
					simbolo.setNumParam(numParam);
			}
	}

	public void setTipoParam(String name, List<String> tipoParam) {
			Symbol simbolo = symbols.get(name);
			if (simbolo != null) {
					simbolo.setTipoParam(tipoParam);
			}
			List<String> modo = new ArrayList<>();
			for(int i = 0; i < simbolo.getNumParam(); i++){
				modo.add("valor");
			}
			simbolo.setModoParam(modo);
	}

	public void setModoParam(String name, List<String> modoParam) {
			Symbol simbolo = symbols.get(name);
			if (simbolo != null) {
					simbolo.setModoParam(modoParam);
			}
	}

	public void setTipoRet(String name, String tipoRet) {
			Symbol simbolo = symbols.get(name);
			if (simbolo != null) {
					simbolo.setTipoRet(tipoRet);
			}
	}

	public void setParam(String name, int param) {
			Symbol simbolo = symbols.get(name);
			if (simbolo != null) {
					simbolo.setParam(param);
			}
	}

	public void setEtiqFuncion(String name, String etiqFuncion) {
			Symbol simbolo = symbols.get(name);
			if (simbolo != null) {
					simbolo.setEtiqFuncion(etiqFuncion);
			}
	}
	public void escribirTS(String fich, int tsCounter) throws IOException {
		PrintWriter writer;
		if(!local){
			writer = new PrintWriter(new FileWriter(fich));
			writer.println("TABLA PRINCIPAL #" + tsCounter + ":\n");
		}
		else{
			writer = new PrintWriter(new FileWriter(fich, true));
			writer.println("TABLA de la FUNCION " + nombre + " #" + tsCounter + ":\n");
		}
		for (Symbol symbol : symbols.values()) {
			writer.println(symbol);
		}
		writer.println("---------------------------------------------------------\n");
		writer.close();
	}
	
	public int buscaTS (String nombre) {
		Symbol s = symbols.get(nombre);
		if(s == null)
			return 0;
		return s.pos;
	}
	
	public String buscaNombre(int pos) {
		String nombre = "";
    Iterator<Symbol> it = symbols.values().iterator();
    boolean encontrado = false;
    while (it.hasNext() && !encontrado) {
        Symbol symbol = it.next();
        if (symbol.pos == pos) {
            nombre = symbol.getName();
						encontrado = true;
        }
    }
		return nombre;
	}
	
	public String buscaTipo(int pos) {
		String tipo = "no";
    Iterator<Symbol> it = symbols.values().iterator();
    boolean encontrado = false;
    while (it.hasNext() && !encontrado) {
        Symbol symbol = it.next();
        if (symbol.pos == pos) {
            tipo = symbol.getTipo();
						if(tipo == null)
							return "no";
						encontrado = true;
        }
    }
		return tipo;
	}
	public List<String> buscaTipoParam(String name) {
		Symbol simbolo = symbols.get(name);
			if (simbolo != null) {
				return simbolo.getTipoParam();
			}
			return null;
	}
	public String buscaTipoRet(int pos) {
		String tipo = "no";
    Iterator<Symbol> it = symbols.values().iterator();
    boolean encontrado = false;
    while (it.hasNext() && !encontrado) {
        Symbol symbol = it.next();
        if (symbol.pos == pos) {
            tipo = symbol.getTipoRet();
						encontrado = true;
        }
    }
		return tipo;
	}
	
	public void anadirTipoTS(int pos, String tipo) {
    Iterator<Symbol> it = symbols.values().iterator();
    boolean asignado = false;
    while (it.hasNext() && !asignado) {
        Symbol symbol = it.next();
        if (symbol.pos == pos) {
            symbol.setTipo(tipo);
            asignado = true;
        }
    }
	}
	
	public void anadirDesplTS(int pos) {
    Iterator<Symbol> it = symbols.values().iterator();
    boolean asignado = false;
    while (it.hasNext() && !asignado) {
        Symbol symbol = it.next();
        if (symbol.pos == pos) {
            symbol.setDespl(this.despl);
						if (symbol.getTipo().equals("entero") || symbol.getTipo().equals("logico"))
							despl = despl + 2;
						else if (symbol.getTipo().equals("cadena")){
							despl = despl + 128;
						}							
            asignado = true;
        }
    }
	}
	public String nuevaetiq(String name){
		funcCounter++;
		return "Et" + name + funcCounter;
	}
}

class AnalizadorSintactico {
	private Token sig_tok = null;
	private Lexer lexico;
	private SymbolTable ts;
	private SymbolTable tsg;
	private SymbolTable tsl;
	int tsActual;
	private PrintWriter escritorParse;
	private String ficheroTS;
	private List<SymbolTable> tsList;
	
	
	public AnalizadorSintactico(Lexer lexico, String parseFile, SymbolTable ts, String ficheroTS) throws IOException{
		this.lexico = lexico;
		this.escritorParse = new PrintWriter(new FileWriter(parseFile));
		this.tsg = ts;
		this.ts = tsg;
		this.tsActual = 0;
		this.ficheroTS = ficheroTS;
		tsList = new ArrayList<>();
		//tsList.add(tsg);
	}
	
	public String buscaTipo(int idpos){
		String tipo;
		tipo = ts.buscaTipo(idpos);
		if(tipo.equals("no") && idpos < 0){
			String name = ts.buscaNombre(idpos);
			/*System.out.println("buscaTipo: name --> " + name);
			ts.borrar(idpos);
			System.out.println("buscaTipo: idpos --> " + idpos);
			idpos = tsg.addSymbol(name);
			System.out.println("buscaTipo: idpos --> " + idpos);*/
			tsg.anadirTipoTS(idpos, "entero");
			tsg.anadirDesplTS(idpos);
			return "entero";
		}
		if(idpos >= 0)
			tipo = tsg.buscaTipo(idpos);
		if(tipo.equals("no") && idpos >= 0){
			tsg.anadirTipoTS(idpos, "entero");
			tsg.anadirDesplTS(idpos);
			return "entero";
		}
		return tipo;
	}
	
	
	public List<String> buscaTipoParam(String name){
		List<String> tipo;
		tipo = tsg.buscaTipoParam(name);
		return tipo;
	}
	public void pedirToken(){
		try{
			sig_tok = lexico.nextToken();
		}
		catch (IOException e) {
      e.printStackTrace();
    }
	}
	public String terminal(){
		String terminal = "";
		if (iguales(sig_tok.getCodigo(), "DIV")){
			terminal = "/";
		}
		else if (iguales(sig_tok.getCodigo(), "ASMULT")){
			terminal = "*=";
		}
		else if (iguales(sig_tok.getCodigo(), "IGUALDAD")){
			terminal = "==";
		}
		else if (iguales(sig_tok.getCodigo(), "ASIG")){
			terminal = "=";
		}
		else if (iguales(sig_tok.getCodigo(), "SUMA")){
			terminal = "+";
		}
		else if (iguales(sig_tok.getCodigo(), "MENOR")){
			terminal = "<";
		}
		else if (iguales(sig_tok.getCodigo(), "NEGAC")){
			terminal = "!";
		}
		else if (iguales(sig_tok.getCodigo(), "COMA")){
			terminal = ",";
		}
		else if (iguales(sig_tok.getCodigo(), "PYC")){
			terminal = ";";
		}
		else if (iguales(sig_tok.getCodigo(), "PARENTESIS") 
			&& iguales(sig_tok.getAtributo(), "1")){
			terminal = "(";
		}
		else if (iguales(sig_tok.getCodigo(), "PARENTESIS") 
			&& iguales(sig_tok.getAtributo(), "2")){
			terminal = ")";
		}
		else if (iguales(sig_tok.getCodigo(), "LLAVE") 
			&& iguales(sig_tok.getAtributo(), "1")){
			terminal = "{";
		}
		else if (iguales(sig_tok.getCodigo(), "LLAVE") 
			&& iguales(sig_tok.getAtributo(), "2")){
			terminal = "}";
		}
		else {
			terminal = minusculas(sig_tok.getCodigo());
		}
		return terminal;
	}
	private void equipara(String t){
		if (iguales(t, "eof") && iguales(sig_tok.getCodigo(), "EOF"))
		{
			return;
		}
		if(iguales(t, "/") && iguales(sig_tok.getCodigo(), "DIV")
			|| iguales(t, "*=") && iguales(sig_tok.getCodigo(), "ASMULT")
			|| iguales(t, "==") && iguales(sig_tok.getCodigo(), "IGUALDAD")
			|| iguales(t, "=") && iguales(sig_tok.getCodigo(), "ASIG")
			|| iguales(t, "+") && iguales(sig_tok.getCodigo(), "SUMA")
			|| iguales(t, "<") && iguales(sig_tok.getCodigo(), "MENOR")
			|| iguales(t, "!") && iguales(sig_tok.getCodigo(), "NEGAC")
			|| iguales(t, ",") && iguales(sig_tok.getCodigo(), "COMA")
			|| iguales(t, ";") && iguales(sig_tok.getCodigo(), "PYC")
			|| iguales(t, "(") && iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "1")
			|| iguales(t, ")") && iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "2")
			|| iguales(t, "{") && iguales(sig_tok.getCodigo(), "LLAVE") && iguales(sig_tok.getAtributo(), "1")
			|| iguales(t, "}") && iguales(sig_tok.getCodigo(), "LLAVE") && iguales(sig_tok.getAtributo(), "2")
			|| iguales(mayusculas(t), sig_tok.getCodigo()))
				pedirToken();
			else{
				System.out.println("Error sintactico en la linea " + lexico.getLineNumber() + ", con el terminal: " + terminal());
				System.exit(2);
			}
	}
	
	public void A_Sint() throws IOException{
		escritorParse.printf("D ");
    escritorParse.flush(); // Asegúrate de vaciar el buffer
		pedirToken();
		P();
		if(!iguales(sig_tok.getCodigo(),"EOF")){
			System.out.println("Error con el analisis sintactico con el token: " + sig_tok.toString());
		}
		tsg.escribirTS(ficheroTS, 1);
		for(int i = 0; i < tsList.size(); i++){
			tsList.get(i).escribirTS(ficheroTS, i+2);
		}
	} 
	
	private void P(){
		if(iguales(sig_tok.getCodigo(), "IF") ||
			iguales(sig_tok.getCodigo(), "VAR") ||
			iguales(sig_tok.getCodigo(), "WHILE") ||
			iguales(sig_tok.getCodigo(), "ID") ||
			iguales(sig_tok.getCodigo(), "OUTPUT") ||
			iguales(sig_tok.getCodigo(), "INPUT") ||
			iguales(sig_tok.getCodigo(), "RETURN"))
		{
			print(1);
			B();
			P();
		}
		else if(iguales(sig_tok.getCodigo(), "FUNCTION")){
			print(2);
			F();
			P();
		}
		else if(iguales(sig_tok.getCodigo(), "EOF")){
			print(3);
			equipara("eof");
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
	}
	
	private String E(){
		String t = "";
		String tr = "";
		String te =  "";
		if(iguales(sig_tok.getCodigo(), "NEGAC") ||
			iguales(sig_tok.getCodigo(), "ID") ||
			iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "1")||
			iguales(sig_tok.getCodigo(), "NUM") ||
			iguales(sig_tok.getCodigo(), "CAD") ||
			iguales(sig_tok.getCodigo(), "TRUE") ||
			iguales(sig_tok.getCodigo(), "FALSE"))
		{
			print(4);
			tr = R();
			te = E1();
			if (te.equals("vacio")){
				t = tr;
			}
			else if (tr.equals(te) && tr.equals("entero")){
				t = "logico";
			}
			else{
				t = "tipo_error";
			}
		}
		
		else {
			System.out.println("Error sintáctico con el terminal " + terminal() + " en la línea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	// Follow de E: ) ; ,
	private String E1() {
		String t = "";
		if (iguales(sig_tok.getCodigo(), "IGUALDAD")) {
			print(5);
			equipara("==");
			String tr = R();
			String te = E1();
			if(te.equals("vacio"))
				t = tr;
			else if (tr.equals(te) && tr.equals("entero")){
				t = "logico";
			}
			else{
				t = "tipo_error";
			}
		}
		else if (iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "2") ||
						iguales(sig_tok.getCodigo(), "PYC") ||
						iguales(sig_tok.getCodigo(), "COMA"))
		{
			print(6);
			t = "vacio";
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	
	private String R() {
		String t = "";
		if(iguales(sig_tok.getCodigo(), "NEGAC") ||
			iguales(sig_tok.getCodigo(), "ID") ||
			iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "1")||
			iguales(sig_tok.getCodigo(), "NUM") ||
			iguales(sig_tok.getCodigo(), "CAD") ||
			iguales(sig_tok.getCodigo(), "TRUE") ||
			iguales(sig_tok.getCodigo(), "FALSE"))
		{
			print(7);
			String tu = U();
			String tr = R1();
			if(tr.equals("vacio"))
				t = tu;
			else if (tr.equals(tu) && tr.equals("entero")){
				t = "logico";
			}
			else{
				t = "tipo_error";
				//System.out.println("E1(): Error semántico en la línea " + lexico.getLineNumber()" : La expresión debe ser de tipo entero ");
			}
		}
		else {
			System.out.println("Error sintáctico con el terminal " + terminal() + " en la línea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	
	private String R1() {
		String t = "";
		if(iguales(sig_tok.getCodigo(), "MENOR")){
			print(8);
			equipara("<");
			String tu = U();
			String tr = R1();
			if(tr.equals("vacio"))
				t = tu;
			else if (tr.equals(tu) && tr.equals("entero")){
				t = "logico";
			}
			else
				t = "tipo_error";
		}
		else if (iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "2") ||
						iguales(sig_tok.getCodigo(), "PYC") ||
						iguales(sig_tok.getCodigo(), "COMA") ||
						iguales(sig_tok.getCodigo(), "IGUALDAD")) {
			print(9);
			t = "vacio";
		}
		else {
			System.out.println("R1(): Error sintáctico con el terminal " + terminal() + " en la línea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
 
 private String U() {
	  String t = "";
		if(iguales(sig_tok.getCodigo(), "NEGAC") ||
			iguales(sig_tok.getCodigo(), "ID") ||
			iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "1")||
			iguales(sig_tok.getCodigo(), "NUM") ||
			iguales(sig_tok.getCodigo(), "CAD") ||
			iguales(sig_tok.getCodigo(), "TRUE") ||
			iguales(sig_tok.getCodigo(), "FALSE"))
		{
			print(10);
			String tv = V();
			String tu = U1();
			if(tu.equals("vacio"))
				t = tv;
			else if (tv.equals(tu) && tv.equals("entero")){
				t = "entero";
			}
			else
				t = "tipo_error";
		}
		else {
			System.out.println("Error sintáctico con el terminal " + terminal() + " en la línea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	
	private String U1() {
		String t = "";
		if(iguales(sig_tok.getCodigo(), "SUMA")){
			print(11);
			equipara("+");
			String tv = V();
			String tu = U1();
			if(tu.equals("vacio"))
				t = tv;
			else if (tv.equals(tu) && tv.equals("entero")){
				t = "entero";
			}
			else
				t = "tipo_error";
		}
		else if (iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "2") ||
						iguales(sig_tok.getCodigo(), "PYC") ||
						iguales(sig_tok.getCodigo(), "COMA") ||
						iguales(sig_tok.getCodigo(), "IGUALDAD") ||
						iguales(sig_tok.getCodigo(), "MENOR")) {
			print(12);
			t = "vacio";
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
 
 private String V() {
		String t = "";
		if(iguales(sig_tok.getCodigo(), "NEGAC") ||
			iguales(sig_tok.getCodigo(), "ID") ||
			iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "1")||
			iguales(sig_tok.getCodigo(), "NUM") ||
			iguales(sig_tok.getCodigo(), "CAD") ||
			iguales(sig_tok.getCodigo(), "TRUE") ||
			iguales(sig_tok.getCodigo(), "FALSE"))
		{
			print(13);
			String tw = W();
			String tv = V1();
			if(tv.equals("vacio"))
				t = tw;
			else if (tw.equals(tv) && tw.equals("entero")){
				t = "entero";
			}
			else
				t = "tipo_error";
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	
	private String V1() {
		String t = "";
		if(iguales(sig_tok.getCodigo(), "DIV")){
			print(14);
			equipara("/");
			String tw = W();
			String tv = V1();	
			if(tv.equals("vacio"))
				t = tw;
			else if (tw.equals(tv) && tw.equals("entero")){
				t = "entero";
			}
			else
				t = "tipo_error";
		}
		else if (iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "2") ||
						iguales(sig_tok.getCodigo(), "PYC") ||
						iguales(sig_tok.getCodigo(), "COMA") ||
						iguales(sig_tok.getCodigo(), "IGUALDAD") ||
						iguales(sig_tok.getCodigo(), "SUMA") ||
						iguales(sig_tok.getCodigo(), "MENOR")) 
		{
			print(15);
			t = "vacio";
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	
	private String W() {
		String tipo = "";
		if (iguales(sig_tok.getCodigo(), "NEGAC")){
			String ztipo;
			print(16);
			equipara("!");
			ztipo = Z();
			if(ztipo.equals("logico")){
				tipo = "logico";
			}
			else {
				tipo = "tipo_error";
				System.out.println("Error semantico en la linea " +
					+ lexico.getLineNumber() +
					": El tipo de la expresion detras de la negacion (!) debe ser de tipo logico");
					System.exit(3);
			}
		}
		else if(iguales(sig_tok.getCodigo(), "ID") ||
			iguales(sig_tok.getCodigo(), "PARENTESIS") && iguales(sig_tok.getAtributo(), "1")||
			iguales(sig_tok.getCodigo(), "NUM") ||
			iguales(sig_tok.getCodigo(), "CAD") ||
			iguales(sig_tok.getCodigo(), "TRUE") ||
			iguales(sig_tok.getCodigo(), "FALSE"))
		{
			print(17);
			tipo = Z();
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return tipo;
	}
	
	private String Z() {
		String t = "";
		if(igual("ID")){
			int idpos = Integer.parseInt(sig_tok.getAtributo());
			print(18);
			equipara("id");
			//if(paramTS == null){
				//return "tipo_error";
			//}
			List<String> paramReales = new ArrayList<>();
			paramReales = Z1();
			boolean iguales = true;
			if(buscaTipo(idpos).equals("funcion")) {
				String name = tsg.buscaNombre(idpos);
				List<String> paramTS = buscaTipoParam(name);
				if(paramTS.size() != paramReales.size()){
					System.out.println("Error semantico en la linea " +
					+ lexico.getLineNumber() +
					": El numero de parametros introducidos para la funcion " + name +
					" es incorrecto");
					System.exit(3);
				}
				for(int i = 0; i < paramTS.size() && iguales; i++){
					iguales = paramTS.get(i).equals(paramReales.get(i));
				}
				if(!iguales){
				t = "tipo_error";
				System.out.println("Error semantico en la linea " +
					+ lexico.getLineNumber() +
					": El tipo de los parametros introducidos para la funcion " + name +
					" es incorrecto");
					System.exit(3);
				}
				else {
					t = tsg.buscaTipoRet(idpos);
				}
			}
			else {
				t = buscaTipo(idpos);
			}
		}
		else if(igual("PARENTESIS", "1")){
			print(19);
			equipara("(");
			t = E();
			equipara(")");
		}
		else if(igual("NUM")){
			print(20);
			equipara("num");
			return "entero";
		}
		else if(igual("CAD")){
			print(21);
			equipara("CAD");
			return "cadena";
		}
		else if(igual("TRUE")){
			print(22);
			equipara("true");
			return "logico";
		} 
		else if(igual("FALSE")){
			print(23);
			equipara("false");
			return "logico";
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	
	private List<String> Z1(){
		List<String> t = new ArrayList<>();
		if(igual("PARENTESIS", "1")){
			print(24);
			equipara("(");
			t = L();
			equipara(")");
		}
		else if(igual("DIV") || igual("SUMA") || igual("MENOR") || igual("IGUALDAD") ||
						igual("PARENTESIS", "2") || igual("PYC") || igual("COMA")) {
			print(25);
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}

	private String S() {
		String tr = "";
		if(igual("ID")){
			print(26);
			int idpos = Integer.parseInt(sig_tok.getAtributo());
			String name = ts.buscaNombre(idpos);
			String tipo = buscaTipo(idpos);
			/*if(tsActual == 1){
				System.out.println("Buscatipo -->" + buscaTipo(idpos) + "   " +ts.buscaNombre(idpos));
				if(buscaTipo(idpos).equals("no")){
					String n = ts.buscaNombre(idpos);
					System.out.println("Nombre: " + n);
					String nid = ts.borrar(idpos); 
					if(nid != null){
					idpos = tsg.addSymbol(nid);
					}
				}
			}*/
			/*
			System.out.println("idpos :" + idpos);
			String n = ts.buscaNombre(idpos);
			System.out.println("Nombre: " + n);
			String nid = ts.borrar(idpos); 
			if(nid != null){
				idpos = tsg.addSymbol(nid);
			}
			*/
			
			equipara("id");
			if(terminal().equals("(") && !tipo.equals("funcion")){
				System.out.println("Error semantico en la linea " +
					+ lexico.getLineNumber() +
					": Funcion no declarada");
					System.exit(1);
			}
			List<String> paramReales;
			paramReales = S1();
			boolean iguales = true;
			if(tipo.equals("funcion")) {
				List<String> paramTS = buscaTipoParam(name);
				for(int i = 0; i < paramTS.size() && iguales; i++){
					iguales = paramTS.get(i).equals(paramReales.get(i));
				}
				if(!iguales){
					tr = "tipo_error";
					System.out.println("Error semantico en la linea " +
					+ lexico.getLineNumber() +
					": El tipo de los parametros para la funcion " + name + " es incorrecto");
				}
				else {
					tr = tsg.buscaTipoRet(idpos);
				}
			}
			else{
				String t = paramReales.get(0);
				if(tipo.equals(t)){
					tr = "vacio";
				}
				else{
					tr = "tipo_error";
					System.out.println("Error semantico en la linea " +
					+ (lexico.getLineNumber() - 1) +
					": El tipo de la expresion no coincide con el tipo del identificador ");
					System.exit(3);
				}
			}
		}
		else if(igual("OUTPUT")){
			print(27);
			equipara("output");
			String t = E();
			if(t.equals("tipo_error")){
				tr = "tipo_error";
				System.out.println("Error semantico en la linea " +
					+ lexico.getLineNumber() +
					": La expresión es incorrecta");
			}
			else
				tr = "vacio";
			equipara(";");
		}
		else if(igual("INPUT")){
			print(28);
			equipara("input");
			int idpos = Integer.parseInt(sig_tok.getAtributo());
			equipara("id");
			String t = buscaTipo(idpos);
			if(t.equals("tipo_error")){
				tr = t;
			}
			else
				tr = "vacio";
			equipara(";");
		}
		else if(igual("RETURN")){
			print(29);
			equipara("return");
			tr = X();
			equipara(";");
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return tr;
	}
	
	private List<String> S1() {
		List<String> t = new ArrayList<>();
		if(igual("ASIG")){
			print(30);
			equipara("=");
			String tipo = E();
			t.add(tipo);
			equipara(";");
		}
		else if(igual("PARENTESIS", "1")){
			print(31);
			equipara("(");
			t = L();
			equipara(")");
			equipara(";");
		}
		else if(igual("ASMULT")){
			print(32);
			equipara("*=");
			String tipo = E();
			t.add(tipo);
			equipara(";");
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	
	/*private void S1(List<String> l) {
		String t = "";
		if(igual("ASIG")){
			print(30);
			equipara("=");
			t = E();
			equipara(";");
		}
		else if(igual("PARENTESIS", "1")){
			print(31);
			equipara("(");
			L(l);
			equipara(")");
			equipara(";");
		}
		else if(igual("ASMULT")){
			print(32);
			equipara("*=");
			E();
			equipara(";");
		}
		else {
			System.out.println("S1(): Error con el análisis sintáctico con el token: " + sig_tok.toString());
		}
	}*/
	
	private List<String> L() {
		List<String> l = new ArrayList<>();
		if(igual("IGUALDAD") ||
			igual("MENOR") ||
			igual("SUMA") ||
			igual("NEGAC") ||
			igual("ID") ||
			igual("PARENTESIS", "1") ||
			igual("NUM") ||
			igual("CAD") ||
			igual("TRUE") ||
			igual("FALSE"))
		{
			print(33);
			String te = E();
			l = Q(te);
		}
		else if(igual("PARENTESIS", "2")){
			print(34);
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return l;
	}
	
	private List<String> Q(String t){
		List<String> l = new ArrayList<>();
		l.add(t);
		List<String> lq = new ArrayList<>();
		if(igual("COMA")){
			print(35);
			equipara(",");
			String te = E();
			lq = Q(te);
			l.addAll(lq);
		}
		else if(igual("PARENTESIS", "2")){
			print(36);
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return l;
	}
	
	private String X(){
		String t = "";
		if(igual("IGUALDAD") ||
			igual("MENOR") ||
			igual("SUMA") ||
			igual("NEGAC") ||
			igual("ID") ||
			igual("PARENTESIS", "1") ||
			igual("NUM") ||
			igual("CAD") ||
			igual("TRUE") ||
			igual("FALSE"))
		{
			print(37);
			t = E();
		}
		else if(igual("PYC"))
		{
			print(38);
			t = "vacio";
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	
	private String B(){
		String tr = "";
		String t = "";
		if(iguales(sig_tok.getCodigo(), "IF")){
			print(39);
			equipara("if");
			equipara("(");
			String te = E();
			if(!te.equals("logico")){
				System.out.println("Error semantico en la linea " 
					+ lexico.getLineNumber() + 
					": La expresion dentro del if no es correcta (su tipo o el de sus elementos no es correcto)");
					System.exit(3);
			}
			equipara(")");
			tr = S();
		}
		else if(iguales(sig_tok.getCodigo(), "VAR")){
			print(40);
			lexico.setDecl(true);
			equipara("var");
			t = T();
			int idpos = Integer.parseInt(sig_tok.getAtributo());
			equipara("id");
			if(idpos < 0){
				String tipo = tsl.buscaTipo(idpos);
				String nombre = tsl.buscaNombre(idpos);
				if(!tipo.equals("no")){
						System.out.println("Error semantico en la linea " 
					+ lexico.getLineNumber() + 
					": La variable " + nombre +
					" que se intenta declarar ya estaba declarada previamente");
					System.exit(3);
				}
			}
			else{
				String tipo = tsg.buscaTipo(idpos);
				String nombre = tsg.buscaNombre(idpos);
				if(!tipo.equals("no")){
						System.out.println("Error semantico en la linea " 
					+ lexico.getLineNumber() + 
					": La variable " + nombre +
					" que se intenta declarar ya estaba declarada previamente");
					System.exit(3);
				}
			}
			equipara(";");
			ts.anadirTipoTS(idpos, t);
			ts.anadirDesplTS(idpos);
			lexico.setDecl(false);
			tr = "vacio";
		}
		else if(iguales(sig_tok.getCodigo(), "ID") ||
						iguales(sig_tok.getCodigo(), "OUTPUT") ||
						iguales(sig_tok.getCodigo(), "INPUT") ||
						iguales(sig_tok.getCodigo(), "RETURN"))
		{
			print(41);
			tr = S();
		}
		else if(iguales(sig_tok.getCodigo(), "WHILE")){
			print(42);
			equipara("while");
			equipara("(");
			String te = E();
			if(!te.equals("logico")){
				System.out.println("Error semantico en la linea " 
					+ lexico.getLineNumber() + 
					": La expresion dentro del while no es de tipo logico");
					System.exit(3);
			}
			equipara(")");
			equipara("{");
			tr = C();
			equipara("}");
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return tr;
	}
	
	private String T(){
		String tipo = "";
		if(igual("INT")){
			print(43);
			equipara("int");
			tipo = "entero";
		}
		else if(igual("BOOLEAN")){
			print(44);
			equipara("boolean");
			tipo = "logico";
		}
		else if(igual("STRING")){
			print(45);
			equipara("string");
			tipo = "cadena";
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return tipo;
	}
	
	private void F() {
		if(igual("FUNCTION")){
			print(46);
			equipara("function");
			String tH = H();
			lexico.setDecl(true);
			int idpos = Integer.parseInt(sig_tok.getAtributo());
			String name = ts.buscaNombre(idpos);
			ts.setTipoRet(name, tH);
			equipara("id");
			ts.anadirTipoTS(idpos, "funcion");
			ts.setEtiqFuncion(name, ts.nuevaetiq(name));
			tsl = new SymbolTable(true);
			ts = tsl;
			ts.nombrar(name);
			tsActual = 1;
			tsList.add(tsl);
			lexico.establecerTSL(tsl);
			lexico.cambioTSL();
			equipara("(");
			List<String> parametros = new ArrayList<>();
			int numParam;
			A(parametros);
			lexico.setDecl(false);
			tsActual = 0;
			lexico.cambioTSG();
			ts = tsg;
			ts.setNumParam(name, parametros.size());
			ts.setTipoParam(name, parametros);
			lexico.cambioTSL();
			ts = tsl;
			tsActual = 1;
			equipara(")");
			equipara("{");
			String tipoC = C();
			if(!tipoC.equals(tH)){
				System.out.println("Error semantico en la linea " 
				+ lexico.getLineNumber() + 
				": El tipo devuelto en el cuerpo" +
				" de la funcion no coincide con el tipo de la funcion declarado en la cabecera");
			}
			equipara("}");
			ts = tsg;
			tsActual = 0;
			lexico.cambioTSG();
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);	
		}
	}
	
	private String H() {
		String t = "";
		if(igual("INT") || igual("BOOLEAN") 
			|| igual("STRING")){
			print(47);
			t = T();
		}
		else if(igual("VOID")){
			print(48);
			equipara("void");
			t = "vacio";
		}
		else {
			System.out.println("Error sintáctico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return t;
	}
	
	private void A(List<String> parametros) {
		String t = "";
		if(igual("INT") || igual("BOOLEAN") 
			|| igual("STRING")){
			print(49);
			t = T();
			parametros.add(t);
			int idpos = Integer.parseInt(sig_tok.getAtributo());
			equipara("id");
			ts.anadirTipoTS(idpos, t);
			ts.anadirDesplTS(idpos);
			K(parametros);
		}
		else if(igual("VOID")){
			print(50);
			equipara("void");
		}
		else {
			System.out.println("Error sintáctico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
	}
	
	private void K(List<String> parametros) {
		String t = "";
		if(igual("COMA")){
			print(51);
			equipara(",");
			t = T();
			parametros.add(t);
			int idpos = Integer.parseInt(sig_tok.getAtributo());
			equipara("id");
			ts.anadirTipoTS(idpos, t);
			ts.anadirDesplTS(idpos);
			K(parametros);
		}
		else if(igual("PARENTESIS", "2")){
			print(52);
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
	}
	
	private String C(){
		String tr = "";
		String tipoRetB = "";
		String tipoRetC = "";
		if(igual("IF") ||
		igual("VAR") ||
		igual("WHILE") ||
		igual("ID") ||
		igual("OUTPUT") ||
		igual("INPUT") ||
		igual("RETURN") ){
			print(53);
			tipoRetB = B();
			tipoRetC = C();
			if (tipoRetB == tipoRetC) {
				tr = tipoRetB;
			}
			else if (tipoRetB.equals("vacio")){
				tr = tipoRetC;
			}
			else if (tipoRetC.equals("vacio")){
				tr = tipoRetB;
			}
			else {
				tr = "tipo_error";
				System.out.println("Error semantico en la linea " 
				+ lexico.getLineNumber() + 
				": Problemas con un retorno en una funcion; Compruebe si hay mas de un return o el tipo de estos");
				System.exit(3);
			}
		}
		else if(igual("LLAVE", "2")){
			tr = "vacio";
			print(54);
		}
		else {
			System.out.println("Error sintactico con el terminal " + terminal() + " en la linea " + lexico.getLineNumber());
			System.exit(2);
		}
		return tr;
	}
	
	private String mayusculas(String s){
		return s.toUpperCase();
	}
	
	private String minusculas(String s){
		return s.toLowerCase();
	}
	private boolean iguales(String s1, String s2){
		return s1.equals(s2);
	}
	
	private void writeRegla(int regla) throws IOException{
    escritorParse.printf("%d", regla);
    escritorParse.flush(); // Asegúrate de vaciar el buffer
	}
	
	private void print(int r){
		escritorParse.printf("%d ", r);
    escritorParse.flush(); // Asegúrate de vaciar el buffer
	}
	private boolean igual(String codigo){
		return iguales(sig_tok.getCodigo(), codigo);
	}
	private boolean igual(String codigo, String atributo){
		return iguales(sig_tok.getCodigo(), codigo) && iguales(sig_tok.getAtributo(), atributo);
	}
	public void close() {
    if (escritorParse != null) {
        escritorParse.close();
    }
	}
}

// Clase principal
public class JSProcessor {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Uso: java JSProcessor <archivo_fuente>");
            return;
        }
        String sourceFile = args[0];
        String tokenOutputFile = "tokens.txt";
        String symbolTableFile = "tabla_de_simbolos.txt";
				String parseFile = "parse.txt";
        Token token;
        try {
            SymbolTable tsg = new SymbolTable(false);
            Lexer lexer = new Lexer(sourceFile, tsg, tokenOutputFile);
            AnalizadorSintactico ASint = new AnalizadorSintactico(lexer, parseFile, tsg, symbolTableFile);
						ASint.A_Sint();
						ASint.close();
            lexer.close(); // Cierra el archivo de tokens
            //tsg.dumpTable(symbolTableFile, 1);
            System.out.println("Analisis completado.");
            System.out.println("Tokens almacenados en: " + tokenOutputFile);
            System.out.println("Tabla de simbolos almacenada en: " + symbolTableFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

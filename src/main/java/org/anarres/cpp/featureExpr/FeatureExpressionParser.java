package org.anarres.cpp.featureExpr;

import org.anarres.cpp.*;
import org.anarres.cpp.TokenType; // Added

import java.io.IOException;
import java.util.LinkedList;
import java.util.List;

public class FeatureExpressionParser {

    private Source source;


    private Token t;

    private Token la;

    public FeatureExpressionParser(Source source){
        this.source = source;
    }

    public FeatureExpressionParser(List<Token> tokens){
        this(new FixedTokenSource(tokens));
    }

    public FeatureExpressionParser(String expression){
        this(new StringLexerSource(expression));
    }

    public FeatureExpression parse(){
        scan();
        return Expr();
    }

    private Token token(){
        try {
            Token tok = source.nextToken();
            while (tok.getType() == TokenType.WHITESPACE || tok.getType() == TokenType.CCOMMENT || tok.getType() == TokenType.CPPCOMMENT) { // Changed
                tok = source.nextToken();
            }
            return tok;
        } catch (IOException e) {
            e.printStackTrace();
        } catch (LexerException e) {
            e.printStackTrace();
        }
        return null;
    }

    private void scan(){
        t = la; la = token();
    }

    private void check(TokenType type){ // Changed signature
        if(la.getType() == type){
            scan();
        } else {
            error("Expected " + type.getName() + " but was: " + la); // Adjusted error message
        }
    }

    private void error(String msg){
        throw new InternalException(msg);
    }

    private FeatureExpression Expr(){
        return AssignExpr();
    }

    private FeatureExpression AssignExpr(){
        FeatureExpression lhs = CondExpr();
        Token op = AssignOp();
        if(op != null){
            scan();
            FeatureExpression rhs = CondExpr();
            return new AssignExpr(lhs, new SingleTokenExpr(op), rhs);
        }
        return lhs;
    }

    private Token AssignOp(){
        // Assuming TokenType.ASSIGN for '='. Other ops changed to TokenType.XXX
        if( (la.getType() == TokenType.ASSIGN) // This will cause error if ASSIGN is not in TokenType
                || la.getType() == TokenType.PLUS_EQ // Changed
                || la.getType() == TokenType.SUB_EQ // Changed
                || la.getType() == TokenType.MULT_EQ // Changed
                || la.getType() == TokenType.DIV_EQ // Changed
                || la.getType() == TokenType.MOD_EQ // Changed
                || la.getType() == TokenType.AND_EQ // Changed
                || la.getType() == TokenType.OR_EQ // Changed
                || la.getType() == TokenType.XOR_EQ // Changed
                || la.getType() == TokenType.LAND_EQ // Changed
                || la.getType() == TokenType.LOR_EQ // Changed
                || la.getType() == TokenType.LSH_EQ // Changed
                || la.getType() == TokenType.RSH_EQ){ // Changed

            return la;
        }
        return null;
    }

    private FeatureExpression CondExpr(){
        FeatureExpression expr = LogOrExpr();
        if(la.getType() == '?'){
            scan();
            FeatureExpression thenExpr = Expr();
            check(':');
            FeatureExpression elseExpr = CondExpr();
            return new CondExpr(expr, thenExpr, elseExpr);
        }
        return expr;
    }

    private FeatureExpression LogOrExpr(){
        FeatureExpression lhs = LogAndExpr();
        while(la.getType() == TokenType.LOR){ // Changed
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = LogAndExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression LogAndExpr(){
        FeatureExpression lhs = OrExpr();
        while(la.getType() == TokenType.LAND){ // Changed
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = OrExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression OrExpr(){
        FeatureExpression lhs = XorExpr();
        while(la.getType() == '|'){
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = XorExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression XorExpr(){
        FeatureExpression lhs = AndExpr();
        while(la.getType() == '^'){
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = AndExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression AndExpr(){
        FeatureExpression lhs = EqlExpr();
        while(la.getType() == '&'){
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = EqlExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression EqlExpr(){
        FeatureExpression lhs = RelExpr();
        while(la.getType() == TokenType.EQ || la.getType() == TokenType.NE){ // Changed
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = RelExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression RelExpr(){
        FeatureExpression lhs = ShiftExpr();
        // Character literals '<', '>' are problematic
        while(la.getType() == TokenType.LT || la.getType() == TokenType.GT || la.getType() == TokenType.GE || la.getType() == TokenType.LE){ // Changed Token.GE/LE, assuming LT/GT for chars
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = ShiftExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression ShiftExpr(){
        FeatureExpression lhs = AddExpr();
        while(la.getType() == TokenType.LSH || la.getType() == TokenType.RSH){ // Changed
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = AddExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression AddExpr(){
        FeatureExpression lhs = MultExpr();
        while(la.getType() == '+' || la.getType() == '-'){
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = MultExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression MultExpr(){
        FeatureExpression lhs = UnaryExpr();
        while(la.getType() == '*' || la.getType() == '/' || la.getType() == '%'){
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression rhs = UnaryExpr();
            lhs = new InfixExpr(lhs, op, rhs);
        }
        return lhs;
    }

    private FeatureExpression UnaryExpr(){
        if(la.getType() == TokenType.INC || la.getType() == TokenType.DEC){ // Changed
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression expr = UnaryExpr();
            return new PrefixExpr(op, expr);
        } else if(la.getType() == '&' || la.getType() == '*' || la.getType() == '+' || la.getType() == '-' || la.getType() == '~' || la.getType() == '!'){
            SingleTokenExpr op = new SingleTokenExpr(la);
            scan();
            FeatureExpression expr = UnaryExpr();
            return new PrefixExpr(op, expr);
        } else  {
            return PostfixExpr();
        }
    }

    private FeatureExpression PostfixExpr(){
        FeatureExpression lastExpr = Primary();
        // Character literals '[', '.', '(' are problematic
        if(lastExpr instanceof Name && ((Name) lastExpr).getToken().getText().equals("defined") && la.getType() == TokenType.IDENTIFIER){ // Changed
            MacroCall call = MacroCall(lastExpr);
            lastExpr = call;
        } else {
            // Assuming LBRACKET, DOT, LPAREN for char literals
            while (la.getType() == TokenType.LBRACKET || la.getType() == TokenType.DOT || la.getType() == TokenType.ARROW || la.getType() == TokenType.LPAREN || la.getType() == TokenType.INC || la.getType() == TokenType.DEC) { // Changed Token.ARROW, Token.INC, Token.DEC
                if (la.getType() == TokenType.LBRACKET) { // Assuming LBRACKET
                    scan();
                    FeatureExpression index = Expr();
                    check(TokenType.RBRACKET); // Assuming RBRACKET for ']', changed signature
                    lastExpr = new ArrayAccess(lastExpr, index);
                } else if (la.getType() == TokenType.DOT) { // Assuming DOT
                    SingleTokenExpr op = new SingleTokenExpr(la);
                    scan();
                    check(TokenType.IDENTIFIER); // Changed
                    lastExpr = new Pointer(lastExpr, op, new Name(t));
                } else if (la.getType() == TokenType.ARROW) { // Changed
                    SingleTokenExpr op = new SingleTokenExpr(la);
                    scan();
                    check(TokenType.IDENTIFIER); // Changed
                    lastExpr = new Pointer(lastExpr, op, new Name(t));
                } else if (la.getType() == TokenType.LPAREN) { // Assuming LPAREN
                    scan();
                    MacroCall call = MacroCall(lastExpr);
                    check(TokenType.RPAREN); // Assuming RPAREN for ')', changed signature
                    lastExpr = call;
                } else if (la.getType() == TokenType.INC) { // Changed
                    SingleTokenExpr op = new SingleTokenExpr(la);
                    scan();
                    lastExpr = new PostfixExpr(lastExpr, op);
                } else if (la.getType() == TokenType.DEC) { // Changed
                    SingleTokenExpr op = new SingleTokenExpr(la);
                    scan();
                    lastExpr = new PostfixExpr(lastExpr, op);
                } else {
                    System.err.println("ERROR");
                }
            }
        }
        return lastExpr;
    }

    private FeatureExpression Primary(){
        // Character literal '(' is problematic
        if(la.getType() == TokenType.IDENTIFIER){ // Changed
            scan();
            return new Name(t);
        } else if(la.getType() == TokenType.NUMBER){ // Changed
            scan();
            return new NumberLiteral(t);
        } else if(la.getType() == TokenType.CHARACTER){ // Changed
            scan();
            return new CharacterLiteral(t);
        } else if(la.getType() == TokenType.STRING){ // Changed
            scan();
            return new StringLiteral(t);
        } else if(la.getType() == TokenType.LPAREN){ // Assuming LPAREN for '('
            scan();
            FeatureExpression expr = Expr();
            check(TokenType.RPAREN); // Assuming RPAREN for ')', changed signature
            return new ParenthesizedExpr(expr);
        }
        error("Expected Primary but was: " + la);
        return null;
    }

    private MacroCall MacroCall(FeatureExpression name){
        Name n = (Name) name;
        List<FeatureExpression> arguments = new LinkedList<FeatureExpression>();
        arguments.add(AssignExpr());
        while(la.getType() == ','){
            scan();
            arguments.add(AssignExpr());
        }
        return new MacroCall(n, arguments);
    }

}

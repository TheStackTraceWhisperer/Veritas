grammar Grrrrreat;

document
    : topLevelStatement* EOF
    ;

topLevelStatement
    : importStatement
    | vocabularyDeclaration
    | modelDeclaration
    | viewsDeclaration
    ;

importStatement
    : IMPORT STRING SEMICOLON?
    ;

vocabularyDeclaration
    : VOCABULARY_KEYWORD softIdentifier? LEFT_BRACE vocabularyStatement* RIGHT_BRACE
    ;

vocabularyStatement
    : importStatement
    | kindDeclaration
    | relationDeclaration
    ;

kindDeclaration
    : KIND softIdentifier tagList? (LEFT_BRACE kindBodyStatement* RIGHT_BRACE)? SEMICOLON?
    ;

kindBodyStatement
    : ALLOWS softIdentifier (COMMA? softIdentifier)* SEMICOLON?
    | TAGS tagValues SEMICOLON?
    | propertyStatement
    ;

relationDeclaration
    : RELATION softIdentifier direction=(DIRECTED | UNDIRECTED)? tagList? (LEFT_BRACE relationBodyStatement* RIGHT_BRACE)? SEMICOLON?
    ;

relationBodyStatement
    : direction=(DIRECTED | UNDIRECTED) SEMICOLON?
    | TAGS tagValues SEMICOLON?
    | propertyStatement
    ;

modelDeclaration
    : MODEL STRING LEFT_BRACE modelStatement* RIGHT_BRACE
    ;

modelStatement
    : importStatement
    | vocabularyDeclaration
    | descriptionStatement
    | tagsStatement
    | relationshipStatement
    | propertyStatement
    | elementDeclaration
    ;

elementDeclaration
    : kind=softIdentifier identifier=softIdentifier displayName=STRING? tagList? (LEFT_BRACE elementStatement* RIGHT_BRACE)? SEMICOLON?
    ;

elementStatement
    : descriptionStatement
    | tagsStatement
    | relationshipStatement
    | propertyStatement
    | elementDeclaration
    ;

relationshipStatement
    : source=softIdentifier operator=arrowOperator target=softIdentifier (COLON relationKind=softIdentifier)? label=STRING? tagList? (LEFT_BRACE relationshipBodyStatement* RIGHT_BRACE)? SEMICOLON?
    ;

relationshipBodyStatement
    : tagsStatement
    | propertyStatement
    ;

arrowOperator
    : RIGHT_ARROW
    | LEFT_ARROW
    | BIDIRECTIONAL_ARROW
    | UNDIRECTED_LINE
    ;

viewsDeclaration
    : VIEWS title=STRING? LEFT_BRACE viewsStatement* RIGHT_BRACE
    ;

viewsStatement
    : importStatement
    | themeDeclaration
    | stylesDeclaration
    | viewDeclaration
    | propertyStatement
    ;

themeDeclaration
    : THEME name=softIdentifier LEFT_BRACE themeStatement* RIGHT_BRACE
    ;

stylesDeclaration
    : STYLES LEFT_BRACE themeStatement* RIGHT_BRACE
    ;

themeStatement
    : canvasStatement
    | nodeStyleStatement
    | edgeStyleStatement
    ;

canvasStatement
    : CANVAS LEFT_BRACE propertyStatement* RIGHT_BRACE
    | CANVAS propertyAssignment (COMMA? propertyAssignment)* SEMICOLON?
    ;

nodeStyleStatement
    : NODE selectorExpression* LEFT_BRACE propertyStatement* RIGHT_BRACE
    ;

edgeStyleStatement
    : EDGE selectorExpression* LEFT_BRACE propertyStatement* RIGHT_BRACE
    ;

selectorExpression
    : key=softIdentifier EQUALS value=propertyValue
    ;

viewDeclaration
    : VIEW key=softIdentifier title=STRING? LEFT_BRACE viewStatement* RIGHT_BRACE
    ;

viewStatement
    : descriptionStatement
    | includeStatement
    | excludeStatement
    | scopeStatement
    | neighborsStatement
    | edgesFilterStatement
    | nodeStyleStatement
    | edgeStyleStatement
    | propertyStatement
    ;

includeStatement
    : INCLUDE ASTERISK SEMICOLON?
    | INCLUDE selectorExpression+ SEMICOLON?
    | INCLUDE softIdentifier (COMMA? softIdentifier)* SEMICOLON?
    ;

excludeStatement
    : EXCLUDE selectorExpression+ SEMICOLON?
    | EXCLUDE softIdentifier (COMMA? softIdentifier)* SEMICOLON?
    ;

scopeStatement
    : SCOPE target=softIdentifier (depthKey=softIdentifier EQUALS depthValue=NUMBER)? SEMICOLON?
    ;

neighborsStatement
    : NEIGHBORS (depthKey=softIdentifier EQUALS depthValue=NUMBER)? SEMICOLON?
    ;

edgesFilterStatement
    : EDGES selectorExpression+ SEMICOLON?
    ;

propertyStatement
    : propertyAssignment SEMICOLON?
    ;

propertyAssignment
    : key=softIdentifier EQUALS value=propertyValue
    ;

propertyValue
    : STRING
    | NUMBER
    | TRUE
    | FALSE
    | NULL
    | softIdentifier
    ;

tagList
    : LEFT_BRACKET (softIdentifier (COMMA? softIdentifier)*)? RIGHT_BRACKET
    ;

tagValues
    : tagList
    | softIdentifier (COMMA? softIdentifier)*
    ;

tagsStatement
    : TAGS tagValues SEMICOLON?
    ;

descriptionStatement
    : DESCRIPTION EQUALS? STRING SEMICOLON?
    ;

softIdentifier
    : IDENTIFIER
    | MODEL
    | VOCABULARY_KEYWORD
    | VIEWS
    | VIEW
    | THEME
    | STYLES
    | KIND
    | RELATION
    | ALLOWS
    | INCLUDE
    | EXCLUDE
    | SCOPE
    | NEIGHBORS
    | NODE
    | EDGE
    | EDGES
    | IMPORT
    | CANVAS
    | TAGS
    | DESCRIPTION
    | DIRECTED
    | UNDIRECTED
    ;

// Arrows before IDENTIFIER so hyphenated identifiers never consume -> or --
BIDIRECTIONAL_ARROW : '<->' ;
RIGHT_ARROW         : '->' ;
LEFT_ARROW          : '<-' ;
UNDIRECTED_LINE     : '--' ;

MODEL               : 'model' ;
VOCABULARY_KEYWORD  : 'vocabulary' ;
VIEWS               : 'views' ;
VIEW                : 'view' ;
THEME               : 'theme' ;
STYLES              : 'styles' ;
KIND                : 'kind' ;
RELATION            : 'relation' ;
ALLOWS              : 'allows' ;
INCLUDE             : 'include' ;
EXCLUDE             : 'exclude' ;
SCOPE               : 'scope' ;
NEIGHBORS           : 'neighbors' ;
NODE                : 'node' ;
EDGE                : 'edge' ;
EDGES               : 'edges' ;
IMPORT              : 'import' ;
CANVAS              : 'canvas' ;
TAGS                : 'tags' ;
DESCRIPTION         : 'description' ;
DIRECTED            : 'directed' ;
UNDIRECTED          : 'undirected' ;

TRUE                : 'true' ;
FALSE               : 'false' ;
NULL                : 'null' ;

LEFT_BRACE          : '{' ;
RIGHT_BRACE         : '}' ;
LEFT_BRACKET        : '[' ;
RIGHT_BRACKET       : ']' ;
COLON               : ':' ;
EQUALS              : '=' ;
COMMA               : ',' ;
SEMICOLON           : ';' ;
ASTERISK            : '*' ;

STRING              : '"' ( '\\' . | ~["\\\r\n] )* '"' ;
NUMBER              : '-'? [0-9]+ ( '.' [0-9]+ )? ;
IDENTIFIER          : [a-zA-Z_] [a-zA-Z0-9_.]* ( '-' [a-zA-Z0-9_.]+ )* ;

LINE_COMMENT        : '//' ~[\r\n]* -> channel(HIDDEN) ;
BLOCK_COMMENT       : '/*' .*? '*/' -> channel(HIDDEN) ;
WHITESPACE          : [ \t\r\n]+ -> skip ;

#include <Stepper.h>

const int revo = 2048;

Stepper Motor(revo, 8, 10, 9, 11);

const int PinJoy = A0;
const int PinBoton = 2;
const int PinIR = 3;
const int PinLDR = A2;

const int RPM_MOTOR = 10;
const int UMBRAL_CENTRO = 50;
long PosicionActual = 0;

void setup() {
  Serial.begin(9600);
  
  Motor.setSpeed(RPM_MOTOR);
  
  pinMode(PinIR, INPUT);
  pinMode(PinBoton, INPUT_PULLUP);
}

void loop() {
  int ValJoy = analogRead(PinJoy);
  int ValLDR = analogRead(PinLDR);
  int ValIR = digitalRead(PinIR);
  int ValBoton = digitalRead(PinBoton);
  int ValorCentro = 512;
  int PasosMover = 0;

  if (ValIR == LOW) {
    Serial.println("Motor volviendo a 0.....");
    long PasosAtras = -PosicionActual;
    Motor.step(PasosAtras);
    PosicionActual = 0;
    delay(1000);
  }
  
  else {
    int Desviacion = ValJoy - ValorCentro;

    if (abs(Desviacion) > UMBRAL_CENTRO) {
      if (ValBoton == LOW) {
        PasosMover = (Desviacion > 0) ? 1 : -1;
      } 
      else {
        PasosMover = map(abs(Desviacion), UMBRAL_CENTRO, 512, 1, 10);
        if (Desviacion < 0) PasosMover *= -1;
      }
    }

    if (PasosMover != 0) {
      Motor.step(PasosMover);
      PosicionActual += PasosMover;
    }
  }

  String Salida = "POS:" + String(PosicionActual) +
                  ",LDR:" + String(ValLDR) + 
                  ",boton:" + (ValBoton == LOW ? "ok" : "normal");
  Serial.println(Salida);

  if (Serial.available()) {
    String Comando = Serial.readStringUntil('\n');
    Comando.trim();
    
    if (Comando == "SET_ZERO") {
      long PasosAtras = -PosicionActual;
      Motor.step(PasosAtras);
      PosicionActual = 0;
      Serial.println("SET_ZERO_OK");
    }
  }

  delay(100);
}

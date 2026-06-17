#include <Wire.h>
#include <LiquidCrystal_I2C.h>
#include <DHT.h>
 
// cảm biến nhiệt độ
#define DHTPIN 2
#define DHTTYPE DHT11
 
DHT dht(DHTPIN, DHTTYPE);
 
#define relayPin 4
 
// cảm biến đát
#define sensor_pin A0
 
LiquidCrystal_I2C lcd(0x27, 16, 2);
 
bool manualMode = false;
 
int soilRaw = 0;
int soilPercent = 0;
 
float temp = 0;
float hum = 0;
 
unsigned long previousMillis = 0;
const long interval = 2000;
 
void setup() {
 
  Serial.begin(9600);
 
  lcd.init();
  lcd.backlight();
 
  dht.begin();
 
  pinMode(relayPin, OUTPUT);
  pinMode(sensor_pin, INPUT);
 
  digitalWrite(relayPin, LOW);
 
  lcd.setCursor(0,0);
  lcd.print("HE THONG TUOI");
 
  lcd.setCursor(0,1);
  lcd.print("KHOI DONG...");
 
  delay(2000);
 
  lcd.clear();
}
 
void loop() {
 
  // kết nối bluetooth
  if (Serial.available()) {
 
    String data = Serial.readString();
 
    data.trim();
 
    // Chế độ ON
    if (data == "ON") {
 
      manualMode = true;
 
      digitalWrite(relayPin, HIGH);
 
      Serial.println("PUMP ON");
 
      lcd.clear();
 
      lcd.setCursor(0,0);
      lcd.print("MANUAL MODE");
 
      lcd.setCursor(0,1);
      lcd.print("PUMP ON");
 
      delay(1000);
    }
 
    // Chế độ OFF
    else if (data == "OFF") {
 
      manualMode = true;
 
      digitalWrite(relayPin, LOW);
 
      Serial.println("PUMP OFF");
 
      lcd.clear();
 
      lcd.setCursor(0,0);
      lcd.print("MANUAL MODE");
 
      lcd.setCursor(0,1);
      lcd.print("PUMP OFF");
 
      delay(1000);
    }
 
    // Chế độ AUTO
    else if (data == "AUTO") {
 
      manualMode = false;
 
      Serial.println("AUTO MODE");
 
      lcd.clear();
 
      lcd.setCursor(0,0);
      lcd.print("AUTO MODE");
 
      delay(1000);
    }
  }
 
  unsigned long currentMillis = millis();
 
  if (currentMillis - previousMillis >= interval) {
 
    previousMillis = currentMillis;
 
    soilRaw = analogRead(sensor_pin);
 
    soilPercent = map(soilRaw, 900, 0, 0, 100); // Chuyển đổi giá trị ADC sang phần trăm độ ẩm 
 
    soilPercent = constrain(soilPercent, 0, 100);
 
    // đọc dữ liệu cảm biến
    temp = dht.readTemperature();
 
    hum = dht.readHumidity();
 
    if (isnan(temp) || isnan(hum)) {
 
      temp = 0;
      hum = 0;
    }
 
    if (!manualMode) {
 
      if (soilPercent < 50) {
 
        digitalWrite(relayPin, HIGH);
      }
      else {
 
        digitalWrite(relayPin, LOW);
      }
    }
 
    // hiển thị LCD
    lcd.clear();
 
    lcd.setCursor(0,0);
 
    lcd.print("S:");
    lcd.print(soilPercent);
    lcd.print("%");
 
    lcd.print(" T:");
    lcd.print(temp,1);
 
    lcd.setCursor(0,1);
 
    lcd.print("H:");
    lcd.print(hum,0);
    lcd.print("% ");
 
    if (manualMode) {
 
      lcd.print("MAN");
    }
    else {
 
      lcd.print("AUTO");
    }
 
    // print ra serial monitor
    Serial.print("Soil:");
    Serial.print(soilPercent);
 
    Serial.print("% Temp:");
    Serial.print(temp);
 
    Serial.print(" Hum:");
    Serial.println(hum);
  }
}

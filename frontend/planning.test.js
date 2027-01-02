import test from "node:test";
import assert from "node:assert/strict";
import {quizzes,schedule,weaknesses} from "./src/planning.js";

test("topic ranking groups company variants and excludes missing scores",()=>{
  const rows=weaknesses([{topic:"Kafka · Simulate TCS",score:"5"},{topic:"Kafka",score:7},{topic:"Java",score:9},{topic:"SQL",score:null}]);
  assert.deepEqual(rows.map(x=>[x.topic,x.average]),[["Kafka",6],["Java",9]]);
  const plan=schedule("2027-01-30","2027-02-02",95,4.6,rows);
  assert.deepEqual(plan.map(x=>x.topic),["Kafka","Core Java","Kafka"]);
  assert.equal(plan[2].date,"2027-02-01");
  assert.ok(plan.every(x=>x.mock+x.review+x.revision===95 && x.level==="Intermediate"));
  assert.deepEqual(schedule("2027-02-01","2027-02-01",60,1,[]),[]);
});
test("each quiz has distinct choices and explanations",()=>{
  assert.equal(Object.keys(quizzes).length,6);
  for(const items of Object.values(quizzes)){
    assert.equal(items.length,3);
    for(const q of items){
      assert.equal(new Set(q.slice(1,4)).size,3);
      assert.ok(q[4]);
    }
  }
});